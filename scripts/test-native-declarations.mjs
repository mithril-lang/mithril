import {spawnSync} from 'node:child_process';
import {existsSync,mkdtempSync,writeFileSync,rmSync,readFileSync} from 'node:fs';
import {tmpdir} from 'node:os';import {resolve,join,delimiter} from 'node:path';import {fileURLToPath} from 'node:url';
const root=fileURLToPath(new URL('../',import.meta.url)),args=process.argv.slice(2);
const dryRun=args.includes('--dry-run');
const stageSetArg=args.indexOf('--stage-set');
const stageSet=process.env.NATIVE_DECLARATIONS_STAGE_SET||(stageSetArg>=0?args[stageSetArg+1]:undefined)||'all';
if(stageSet!=='all'&&stageSet!=='representative')throw Error('Unknown stage set: '+stageSet+' (expected all|representative)');
const mainArgs=args.filter(a=>a!=='--dry-run'&&a!=='--stage-set'&&a!==stageSet);
if(!dryRun&&(mainArgs.length!==6||mainArgs[0]!=='--engine'||mainArgs[2]!=='--typescript'||mainArgs[4]!=='--type-roots'))throw Error('usage: test-native-declarations --engine <nbb cli.js> --typescript <typescript.js> --type-roots <@types directory> [--stage-set all|representative] [--dry-run]');
const [engine,compiler,typeRoots]=dryRun?['dry-run','dry-run','dry-run']:[resolve(mainArgs[1]),resolve(mainArgs[3]),resolve(mainArgs[5])];
if(!dryRun){for(const p of [engine,compiler,typeRoots])if(!existsSync(p))throw Error('Pinned toolchain not found');
if(JSON.parse(readFileSync(join(typeRoots,'node/package.json'),'utf8')).version!=='26.6.3')throw Error('Ambient Node type version drift');}
const dir=mkdtempSync(join(tmpdir(),'mithril-declaration-tests-')),marker=join(dir,'launcher'),config=join(dir,'offline.edn');
try{
 if(!dryRun){
 writeFileSync(config,`{:paths [${JSON.stringify(join(root,'src'))} ${JSON.stringify(join(root,'vendor/src'))}]}`);
 for(const n of ['java','javac','clojure','clj','bb'])writeFileSync(join(dir,n),'#!/bin/sh\n: > "$MITHRIL_DECLARATIONS_LAUNCHER"\nexit 97\n',{mode:0o755});
 }
 // Independent qualifications keep their own bounded process and the same offline guards.
 // Item 224 Phase1 FREEZE: PRs run the 10-stage representative set; nightly/main run all 37.
 const stages=[['native-js-declarations','compile-declarations.cljc'],
  ['native-class-declarations','compile.cljc'],
  ['native-interface-signatures','compile.cljc'],
  ['native-declaration-merging','compile.cljc'],
  ['native-declaration-program','compile.cljc'],
  ['native-module-augmentation','compile.cljc'],
  ['native-erased-enums','compile.cljc'],
  ['native-cordis-complete-types','compile.cljc'],
  ['native-variadic-tuples','compile.cljc'],
  ['native-const-generics','compile.cljc'],
  ['native-default-exports','compile.cljc'],
  ['native-mutable-declarations','compile.cljc'],
  ['native-global-declarations','compile.cljc'],
  ['native-schema-sdk','compile.cljc'],
  ['native-esm-externals','compile.cljc'],
  ['native-esm-namespaces','compile.cljc'],
  ['native-loader-leaves','compile.cljc'],
  ['native-loader-sdk','compile.cljc'],
  ['native-index-signatures','compile.cljc'],
  ['native-include-sdk','compile.cljc'],
  ['native-yaml-source','compile.cljc'],
  ['native-umd-declarations','compile.cljc'],
  ['native-runtime-only-declarations','compile.cljc'],
  ['native-exported-namespace','compile.cljc'],
  ['native-scope-core','compile.cljc'],
  ['native-scope-sdk','compile.cljc'],
  ['native-brand-sdk','compile.cljc'],
  ['native-private-fields','compile.cljc'],
  ['native-values-sdk','compile.cljc'],
  ['native-crypto-timeout-sdk','compile.cljc'],
  ['native-protocol-sdk','compile.cljc'],
  ['native-attachment-sdk','compile.cljc'],
  ['native-tagged-templates','compile.cljc'],
  ['native-declaration-symbol-spaces','compile.cljc'],
  ['native-declaration-composition','compile.cljc'],
  ['native-js-identifiers','compile.cljc'],
  ['native-esm-subpaths','compile.cljc'],
 ];
 const representative=[...new Set(['native-js-declarations','native-class-declarations','native-interface-signatures','native-declaration-program','native-exported-namespace','native-attachment-sdk','native-protocol-sdk','native-umd-declarations','native-include-sdk','native-schema-sdk'])];
 const selected=stageSet==='representative'?stages.filter(([name])=>representative.includes(name)):stages;
 console.log('Stage set: '+stageSet+' ('+selected.length+' stages)');
 for(const [name] of selected)console.log('Declaration qualification stage: '+name);
 if(dryRun){console.log('Dry run complete; no stages executed.');}else{
 for(const [name,control] of selected){
  const started=Date.now();
  const r=spawnSync(process.execPath,[engine,'--config',config,'-cp','src',`test/qualification/${name}/controls/${control}`],{cwd:root,stdio:'inherit',timeout:300000,env:{...process.env,TZ:'UTC',PATH:dir+delimiter+process.env.PATH,MITHRIL_DECLARATIONS_LAUNCHER:marker,MITHRIL_DECLARATIONS_ENGINE:engine,MITHRIL_DECLARATIONS_TYPESCRIPT:compiler,MITHRIL_DECLARATIONS_TYPE_ROOTS:typeRoots}});
  if(existsSync(marker))throw Error('Forbidden JVM/dependency launcher');
  if(r.error||r.status!==0)throw r.error||Error(`Native declaration qualification failed (${name}): ${r.status}`);
  console.log(`Declaration qualification stage passed: ${name} (${Date.now()-started}ms)`);
 }
 console.log('Mithril declaration AST admitted, full original strict type consumers and both runtime CLI targets verified; no JVM/source delegation.');
 }
}finally{rmSync(dir,{recursive:true,force:true});}
