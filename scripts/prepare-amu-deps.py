"""Materialize Amu's monorepo lock pin and verify every locked library tree.

Amu's deps-lock.edn (version 2) pins its libraries as lib/<id> trees of one
kotoba-lang/kotoba commit. Amu still verifies the lock, dependency paths, the
checkout's HEAD and each tree itself; this preparation fetches that one
checkout (full history, sparse to the locked lib/<id> directories) up front
and fails loudly on any disagreement. It never changes the lock or compiler.

Each lock entry is read as an EDN map, so key order does not matter, but the
entry must consist only of known keys with string (or, for :paths, vector of
string) values; anything else raises.
"""
import argparse, hashlib, pathlib, re, subprocess

KOTOBA = ('io.github.kotoba-lang/kotoba', 'https://github.com/kotoba-lang/kotoba.git')
REQUIRED = ('coordinate', 'git-repo', 'git-url', 'git-sha', 'git-subdir', 'git-tree')
OPTIONAL = ('paths',)
STRING = r'"[^"\\\n]*"'
VALUE = re.compile(r'\s*(' + STRING + r'|\[(?:\s*' + STRING + r')*\s*\])')
KEY = re.compile(r'\s*:([a-z][a-z0-9-]*)(?=[\s"\[])')
# Innermost maps that carry a :coordinate or :git-* key are lock entries.
ENTRY = re.compile(r'\{([^{}]*)\}')
ENTRY_KEY = re.compile(r':(?:coordinate|git-[a-z-]+)\s')


def parse_entry(body):
    """Parse the inside of one lock-entry map into a dict."""
    fields, pos = {}, 0
    while body[pos:].strip():
        key = KEY.match(body, pos)
        if not key:
            raise ValueError('unsupported lock entry shape: ' + body.strip()[:80])
        name = key[1]
        if name not in REQUIRED + OPTIONAL:
            raise ValueError('unsupported lock entry key :' + name)
        if name in fields:
            raise ValueError('duplicate lock entry key :' + name)
        value = VALUE.match(body, key.end())
        if not value:
            raise ValueError('unsupported value for lock entry key :' + name)
        raw = value[1]
        if (name == 'paths') != raw.startswith('['):
            raise ValueError('unsupported value for lock entry key :' + name)
        fields[name] = re.findall(STRING, raw) if name == 'paths' else raw[1:-1]
        pos = value.end()
    missing = [k for k in REQUIRED if k not in fields]
    if missing:
        raise ValueError('lock entry missing :' + ' :'.join(missing))
    if not re.fullmatch(r'[0-9a-f]{40}', fields['git-sha']) or not re.fullmatch(r'[0-9a-f]{40}', fields['git-tree']):
        raise ValueError('lock entry git-sha/git-tree must be full 40-hex ids: ' + fields['coordinate'])
    return fields


def parse_lock(lock, deps_bytes):
    """Validate a version-2 Amu lock and return (sha, entries)."""
    if not re.search(r':lock/version 2\b', lock):
        raise ValueError('unsupported Amu dependency lock version (expected 2, the monorepo lock)')
    digest = re.search(r':lock/deps-digest "([0-9a-f]{64})"', lock)
    if not digest or hashlib.sha256(deps_bytes).hexdigest() != digest[1]:
        raise ValueError('Amu dependency lock is stale')
    entries = [parse_entry(m[1]) for m in ENTRY.finditer(lock) if ENTRY_KEY.search(m[1])]
    if not entries or len(entries) != len(re.findall(r':coordinate\s', lock)):
        raise ValueError('unsupported lock entry shape')
    repos = {(e['git-repo'], e['git-url'], e['git-sha']) for e in entries}
    if len(repos) != 1 or next(iter(repos))[:2] != KOTOBA:
        raise ValueError('Amu lock must pin kotoba-lang/kotoba at exactly one commit')
    for e in entries:
        if not re.fullmatch(r'io\.github\.kotoba-lang/[a-z0-9-]+', e['coordinate']) or not re.fullmatch(r'lib/[A-Za-z0-9._-]+', e['git-subdir']):
            raise ValueError('unexpected dependency coordinate or subdirectory')
    return next(iter(repos))[2], entries


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--amu-root', required=True, type=pathlib.Path)
    p.add_argument('--gitlibs', required=True, type=pathlib.Path)
    a = p.parse_args()
    sha, entries = parse_lock((a.amu_root / 'deps-lock.edn').read_text(), (a.amu_root / 'deps.edn').read_bytes())
    repo, url = KOTOBA
    path = a.gitlibs / 'libs' / repo / sha

    def git(*args):
        return subprocess.run(['git', '-C', str(path), *args], check=True, text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=600).stdout.strip()

    if not path.exists():
        path.mkdir(parents=True)
        git('init', '--quiet')
        git('sparse-checkout', 'set', '--cone', *sorted({e['git-subdir'] for e in entries}))
        git('fetch', '--quiet', url, sha)
        git('checkout', '--quiet', '--detach', sha)
    if git('rev-parse', 'HEAD') != sha:
        raise ValueError('dependency revision mismatch')
    for e in entries:
        if git('rev-parse', 'HEAD:' + e['git-subdir']) != e['git-tree']:
            raise ValueError('dependency tree mismatch: ' + e['coordinate'] + ' ' + e['git-subdir'])
    print('Materialized kotoba-lang/kotoba@' + sha[:12] + ' and verified ' + str(len(entries)) + ' locked library trees without JVM or shallow fetch')


if __name__ == '__main__':
    main()
