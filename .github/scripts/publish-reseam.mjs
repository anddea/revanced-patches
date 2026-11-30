import { execFileSync } from 'node:child_process';
import { writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

export function publish(_config, { cwd, env, nextRelease }) {
  const notesPath = 'build/release-notes.md';
  writeFileSync(resolve(cwd, notesPath), nextRelease.notes, 'utf8');

  execFileSync(env.RESEAM_BIN, [
    'release', 'patches', 'build/reseam/rvx-patches.reseam',
    '--tag', nextRelease.gitTag,
    '--notes', notesPath,
  ], { cwd, env, stdio: 'inherit' });
}
