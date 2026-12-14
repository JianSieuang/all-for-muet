"""Build the study page from the source files.

Run from anywhere:  python3 source/build.py
Writes:
  public/index.html   the page for Docker and GitHub Pages (installable on a phone)
  dist/artifact.html  the page published on claude.ai
"""
import os
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
read = lambda f: open(os.path.join(HERE, f), encoding='utf-8').read()

s = read('src.html')
extra = read('extra.txt').strip().replace('`', '')
a = s.index('const EXTRA=`') + len('const EXTRA=`'); b = s.index('`;', a)
s = s[:a] + extra + s[b:]
for f in ['vocab.js', 'grammar.js']:
    tag = '<script src="%s"></script>' % f
    assert tag in s, tag
    s = s.replace(tag, '<script>\n' + read(f) + '\n</script>')

GENERAL = ('Writing is where most Band 3.5 candidates lose marks. Raise it, and Band 4 is within '
           'reach. Start here: every weak sentence can be rewritten.')
assert GENERAL in s

# claude.ai version: your own intro from source/personal.txt (git ignores that file), no app manifest
p = os.path.join(HERE, 'personal.txt')
mine = s.replace(GENERAL, open(p, encoding='utf-8').read().strip()) if os.path.exists(p) else s
os.makedirs(os.path.join(ROOT, 'dist'), exist_ok=True)
open(os.path.join(ROOT, 'dist', 'artifact.html'), 'w', encoding='utf-8').write(mine)

# public version: general intro (the site may be public) and home-screen app tags
pub = s
APP = ('<link rel="manifest" href="manifest.webmanifest" crossorigin="use-credentials">\n'
       '<link rel="icon" href="icons/icon-192.png">\n'
       '<link rel="apple-touch-icon" href="icons/apple-touch-icon.png">\n'
       '<meta name="apple-mobile-web-app-capable" content="yes">\n'
       '<meta name="mobile-web-app-capable" content="yes">\n'
       '<meta name="apple-mobile-web-app-title" content="MUET Kit">\n')
pub = pub.replace('<meta name="theme-color" content="#1d49c9">', '<meta name="theme-color" content="#1d49c9">\n' + APP, 1)
os.makedirs(os.path.join(ROOT, 'public'), exist_ok=True)
open(os.path.join(ROOT, 'public', 'index.html'), 'w', encoding='utf-8').write(pub)
print('built public/index.html and dist/artifact.html')
