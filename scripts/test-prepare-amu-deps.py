"""Unit tests for scripts/prepare-amu-deps.py lock parsing (no network)."""
import hashlib, importlib.util, pathlib, unittest

_spec = importlib.util.spec_from_file_location('prepare_amu_deps', pathlib.Path(__file__).with_name('prepare-amu-deps.py'))
m = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(m)

DEPS = b'{:deps {}}\n'
SHA = 'b' * 40
FIELDS = [
    (':coordinate', '"io.github.kotoba-lang/abi"'),
    (':git-repo', '"io.github.kotoba-lang/kotoba"'),
    (':git-url', '"https://github.com/kotoba-lang/kotoba.git"'),
    (':git-sha', '"' + SHA + '"'),
    (':git-subdir', '"lib/kotoba.abi"'),
    (':git-tree', '"' + 'c' * 40 + '"'),
    (':paths', '["src" "test"]'),
]


def lock(fields):
    entry = '{' + '\n   '.join(k + ' ' + v for k, v in fields) + ' }'
    return ('{:lock/version 2\n :lock/deps-digest "' + hashlib.sha256(DEPS).hexdigest()
            + '"\n :deps\n [' + entry + ']}\n')


class ParseLock(unittest.TestCase):
    def test_lock_v2_order(self):
        sha, entries = m.parse_lock(lock(FIELDS), DEPS)
        self.assertEqual(sha, SHA)
        self.assertEqual(entries[0]['git-subdir'], 'lib/kotoba.abi')
        self.assertEqual(entries[0]['paths'], ['"src"', '"test"'])

    def test_order_independent(self):
        # Old order (no :git-repo between :coordinate and :git-url) and a shuffled one.
        for order in ([0, 2, 3, 1, 4, 5, 6], [6, 5, 4, 3, 2, 1, 0]):
            sha, entries = m.parse_lock(lock([FIELDS[i] for i in order]), DEPS)
            self.assertEqual((sha, entries[0]['coordinate']), (SHA, 'io.github.kotoba-lang/abi'))

    def test_missing_key_refused(self):
        for i in range(6):
            with self.assertRaisesRegex(ValueError, 'missing'):
                m.parse_lock(lock(FIELDS[:i] + FIELDS[i + 1:]), DEPS)

    def test_unknown_or_duplicate_key_refused(self):
        with self.assertRaisesRegex(ValueError, 'unsupported lock entry key'):
            m.parse_lock(lock(FIELDS + [(':git-tag', '"v1"')]), DEPS)
        with self.assertRaisesRegex(ValueError, 'duplicate'):
            m.parse_lock(lock(FIELDS + [FIELDS[3]]), DEPS)

    def test_other_repo_or_stale_refused(self):
        other = [(k, '"https://example.invalid/x.git"' if k == ':git-url' else v) for k, v in FIELDS]
        with self.assertRaisesRegex(ValueError, 'exactly one commit'):
            m.parse_lock(lock(other), DEPS)
        with self.assertRaisesRegex(ValueError, 'stale'):
            m.parse_lock(lock(FIELDS), b'{}')


if __name__ == '__main__':
    unittest.main()
