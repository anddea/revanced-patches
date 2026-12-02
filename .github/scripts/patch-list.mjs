import { readFileSync, writeFileSync } from 'node:fs';

const [listPath, templatePath, readmePath] = process.argv.slice(2);

const appNames = {
	'com.google.android.apps.youtube.music': 'YouTube Music',
	'com.google.android.youtube': 'YouTube',
};
const header = '| 💊 Patch | 📜 Description | 🏹 Target Version |\n|:--------:|:--------------:|:-----------------:|';

const { patches } = JSON.parse(readFileSync(listPath, 'utf8'));
const apps = new Map();
for (const patch of patches.filter((p) => !p.hidden && p.compatibility.kind === 'packages')) {
	for (const { package: name, versions } of patch.compatibility.packages) {
		apps.set(name, [...(apps.get(name) ?? []), { patch, versions }]);
	}
}

const target = (versions) =>
	!versions?.length ? 'ALL' : versions.length === 1 ? versions[0] : `${versions[0]} ~ ${versions.at(-1)}`;
const byName = (a, b) => (a.patch.name < b.patch.name ? -1 : a.patch.name > b.patch.name ? 1 : 0);

const table = [...apps]
	.sort(([, a], [, b]) => b.length - a.length)
	.map(([name, rows]) =>
		[
			`### [📦 ${appNames[name] ?? name}](https://play.google.com/store/apps/details?id=${name})`,
			'<details>\n',
			header,
			...rows.sort(byName).map(({ patch, versions }) => `| \`${patch.name}\` | ${patch.description ?? ''} | ${target(versions)} |`),
			'</details>\n\n',
		].join('\n'),
	)
	.join('');

writeFileSync(readmePath, readFileSync(templatePath, 'utf8').replace(/\{\{\s?table\s?}}/, table));
