# MUET Writing Kit

A study site for MUET Writing: sentence upgrades, essay templates, a model
essay, 17 grammar topics with tests, 1,000 words with Chinese meanings, and a
checklist. Tap any word to see its meaning in Chinese.

Pages: Home · Templates · Model essay · Grammar · 1,000 words · Linkers · Technique · Checklist.

At the top of Home, choose your current band and your target (Band 3.5 to 5+).
The site then adapts to that level:

- the intro and a plan showing what examiners want at that band, and the total score you need
- the grammar topics and word sets to do first, moved to the top and marked **Focus**
- for Band 4.5 and above, a Band 5 rewrite of each example sentence, with Chinese
- advice on the Templates and Model essay pages for that level
It works on a phone, and you can add it to your home screen like an app.

## Android app and Home screen widget

`android/` is a small app with the same 1,000 words as flashcards on the Home
screen, plus the technique tips and practice. Get it from
[the website](https://jiansieuang.github.io/all-for-muet/public/muet-word-cards.apk).
It works offline. Its one network request asks this site for `public/app.json`,
at most every 12 hours when the app is opened, to see if a newer version exists.

To publish a new version:

1. Raise `versionCode` and `versionName` in `public/app.json`, and write what is new in `notes`.
2. Run `python3 source/build.py`, then in `android/` run `./gradlew testDebugUnitTest assembleRelease`.
   This needs `android/signing.properties` with `storeFile`, `storePassword` and `keyAlias`.
3. Copy `android/app/build/outputs/apk/release/app-release.apk` to `public/muet-word-cards.apk`.
4. Commit and push. Installed apps then offer the update.

Keep the signing key safe and never commit it. Android only installs an update
that is signed with the same key. The words are in `source/vocab.js`, the tips in
`source/tips.json`, and the widget layouts come from `android/gen_res.py`.

## Three ways to use it

| Way | Cost | Progress is saved |
|---|---|---|
| The claude.ai link | Free | In your Claude account, the same on every device |
| GitHub Pages | Free | In each browser only (phone and laptop keep separate progress) |
| Docker on your computer | Free | In a SQLite database on your computer, the same on every device that can reach it |

## Put it on GitHub

1. On github.com, click **New repository**. Give it a name such as
   `muet-writing-kit`, choose **Private** or **Public**, and leave
   "Add a README" unticked.
2. In this folder, run these (change `YOUR-NAME` to your GitHub username):

```bash
git remote add origin https://github.com/YOUR-NAME/muet-writing-kit.git
```

```bash
git push -u origin main
```

GitHub asks you to sign in the first time. After a change, save it with:

```bash
git add -A
```

```bash
git commit -m "Describe what you changed"
```

```bash
git push
```

## Free website with GitHub Pages

1. On GitHub, open the repository's **Settings → Pages**.
2. Under **Build and deployment → Source**, choose **Deploy from a branch**,
   then **main** and **/ (root)**, and click **Save**.
3. After a minute or two, your site is at
   `https://YOUR-NAME.github.io/muet-writing-kit/` (use your repository's name).
   It opens the site in `public/`, and updates by itself after every push.

Free accounts can use Pages only with a **public** repository. A public
repository and site can be seen by anyone who has the link. Nothing personal
is in it: your own default level and intro live in `source/personal.json`, which git ignores.

GitHub Pages has no server, so progress is kept in that browser only.

## Use it on your phone

Open the site in your phone's browser, then:

- **iPhone (Safari):** tap Share, then **Add to Home Screen**.
- **Android (Chrome):** tap the ⋮ menu, then **Add to Home screen** or **Install app**.

It opens full screen with its own icon. The blue menu at the top scrolls
sideways to show more pages.

## Run it with Docker (progress shared across devices)

You need Docker Desktop (Windows or Mac) or Docker on Linux.

```bash
docker compose up -d --build
```

Open http://localhost:8080 on your computer.

To use it on your phone on the same Wi-Fi, open your computer's local IP, for
example http://192.168.1.20:8080. On Windows, `ipconfig` shows it as
"IPv4 Address".

Away from home, you can reach it for free with
[Tailscale](https://tailscale.com) (install it on your computer and phone) or
a Cloudflare Tunnel. Set a password first (see below).

### Add a password

```bash
APP_PASSWORD=choose-a-password docker compose up -d
```

On Windows PowerShell:

```powershell
$env:APP_PASSWORD="choose-a-password"; docker compose up -d
```

The browser asks for a username (type anything) and that password.

### Your data

- It is stored in the Docker volume `muet-data`, in the file `/data/progress.db`.
- It survives restarts and rebuilds. `docker compose down` keeps it, but
  `docker compose down -v` deletes it.
- To back it up:

```bash
docker cp muet-kit:/data/progress.db ./progress-backup.db
```

- To see your test history as JSON, open http://localhost:8080/api/results.

### Stop it

```bash
docker compose down
```

## Edit the content

All the content is in `source/`. After you change something, rebuild:

```bash
python3 source/build.py
```

This writes `public/index.html`, used by Docker and GitHub Pages, and
`dist/artifact.html`, used for the claude.ai version.

| File | What it is |
|---|---|
| `source/src.html` | The page: text, styles and code |
| `source/vocab.js` | The 1,000 words, one line each: `word\|part of speech\|中文\|example` |
| `source/grammar.js` | Grammar topics, one line each: `wrong\|correct\|why\|中文` |
| `source/extra.txt` | More tap-to-translate meanings |
| `source/personal.json` | Optional, not in git: your default level and intro for the claude.ai copy, e.g. `{"now": "3.5", "goal": "4.0", "lede": "…"}` |
| `public/` | The built site, with the app icon and manifest |
| `index.html`, `.nojekyll` | For GitHub Pages: opens `public/` |
| `server.js` | Serves `public/` and saves progress (`/api/progress`, `/api/results`) |
| `Dockerfile`, `docker-compose.yml` | Container setup |
