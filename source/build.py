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

import json
tips = json.loads(read('tips.json'))
for x in tips['practice']:
    assert len(x['o']) == len(x['why']) == 4 and 0 <= x['a'] < 4, x['q']
s = s.replace('<script src="tips.js"></script>', '<script>const TIPS=%s,PRACTICE=%s;</script>' % tuple(json.dumps(tips[k], ensure_ascii=False).replace('</', '<\\/') for k in ('tips', 'practice')))

# claude.ai version: your own default level and intro from source/personal.json
# (git ignores that file), and no app manifest
p = os.path.join(HERE, 'personal.json')
mine = s
if os.path.exists(p):
    me = json.load(open(p, encoding='utf-8'))
    assert 'const MINE=null;' in s
    mine = s.replace('const MINE=null;', 'const MINE=' + json.dumps(me, ensure_ascii=False) + ';')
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

# the Android app's word list: "# name" starts a set, then one word on each line
import re
NAMES = ('Essay verbs I,Essay verbs II,Adjectives I,Adjectives II,Abstract nouns,Linkers,Opinion,Cause and effect,Technology,Education,'
         'Environment,Health,Society,Economy,Government,Science,Transport,Values,Collocations,Phrasal verbs').split(',')
sets = re.findall(r'w:`(.*?)`', read('vocab.js'), re.S)
assert len(sets) == len(NAMES), 'give each word set a short name in NAMES'
assets = os.path.join(ROOT, 'android', 'app', 'src', 'main', 'assets')
os.makedirs(assets, exist_ok=True)
open(os.path.join(assets, 'words.txt'), 'w', encoding='utf-8').write(''.join('# %s\n%s\n' % (n, w.strip()) for n, w in zip(NAMES, sets)))
open(os.path.join(assets, 'tips.json'), 'w', encoding='utf-8').write(json.dumps(tips, ensure_ascii=False))
print('built android words and tips')
