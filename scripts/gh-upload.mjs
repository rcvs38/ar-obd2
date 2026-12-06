#!/usr/bin/env node
/**
 * scripts/gh-upload.mjs — GitHub Release varliklarini (APK/EXE) otomatik yukler.
 * Kullanim:
 *   set GH_TOKEN=ghp_xxx
 *   node scripts/gh-upload.mjs v1.0.1 release/AR-OBD2.apk release/AR-OBD2_Setup-1.0.1.exe
 *
 * CI workflow dosyasi (.github/workflows/build-and-release.yml) bu isi zaten
 * otomatik yapar; bu betik sadece elle yukleme ihtiyacinda kullanilir.
 */
import { execSync } from "node:child_process";
import fs from "node:fs";

const [tag, ...files] = process.argv.slice(2);
if (!tag || files.length === 0) {
  console.error("Kullanim: node scripts/gh-upload.mjs <v1.0.1> <dosya1> <dosya2>...");
  process.exit(1);
}

const token = process.env.GH_TOKEN;
if (!token) {
  console.error("GH_TOKEN ortam degiskeni gerekli. (gh auth token ile uretin)");
  process.exit(1);
}

const repo = process.env.GITHUB_REPOSITORY || run("git remote get-url origin")
  .replace(/^https:\/\/github.com\//, "").replace(/\.git$/, "").trim();

console.log(`Repo: ${repo}  Tag: ${tag}`);

// Release'i olustur (yoksa)
try {
  execSync(
    `gh release create "${tag}" --repo "${repo}" --title "AR-OBD2 ${tag}" --notes "AR-OBD2 ${tag} — APK + EXE" --draft=false -R "${repo}"`,
    { stdio: "inherit", env: { ...process.env, GH_TOKEN: token } }
  );
} catch {
  console.log(`Release ${tag} zaten var veya olusturulamadi; dosya yuklemeye devam.`);
}

for (const f of files) {
  if (!fs.existsSync(f)) { console.error(`Dosya yok: ${f}`); continue; }
  console.log(`Yukleniyor: ${f}`);
  execSync(`gh release upload "${tag}" "${f}" --repo "${repo}" --clobber -R "${repo}"`, {
    stdio: "inherit",
    env: { ...process.env, GH_TOKEN: token },
  });
}
console.log("Tamam.");

function run(cmd) {
  return execSync(cmd, { encoding: "utf8" }).trim();
}
