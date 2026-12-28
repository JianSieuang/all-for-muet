"""Writes the layouts and icons in app/src/main/res. The five widget layouts share their parts, so they are made here."""
import os
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'app/src/main/res')
def put(path, text):
    os.makedirs(os.path.dirname(os.path.join(RES, path)), exist_ok=True)
    with open(os.path.join(RES, path), 'w', encoding='utf-8') as f: f.write('<?xml version="1.0" encoding="utf-8"?>\n' + text.strip() + '\n')
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
def attrs(**k): return ' '.join('android:%s="%s"' % (a, v) for a, v in k.items())
def el(tag, w, h, *kids, ns=False, **k):
    head = '<%s %s%s' % (tag, NS + ' ' if ns else '', attrs(layout_width=w, layout_height=h, **k))
    return head + ('>\n' + '\n'.join(x for x in kids if x) + '\n</%s>' % tag if kids else ' />')
WC, MP = 'wrap_content', 'match_parent'
def row(w, h, *kids, **k): return el('LinearLayout', w, h, *kids, orientation='horizontal', gravity='center_vertical', baselineAligned='false', **k)
def col(w, h, *kids, **k): return el('LinearLayout', w, h, *kids, orientation='vertical', **k)
def text(id, color, size, w=MP, h=WC, **k): return el('TextView', w, h, id='@+id/' + id, textColor='@color/' + color, textSize=size, **k)
def gap(w='0dp', h='1dp', **k): return el('FrameLayout', w, h, **k)   # RemoteViews has no Space or View
GROW = dict(layout_weight='1')
slack = gap(id='@+id/slack', **GROW)
tag = text('tag', 'on_accent', '13dp', WC, '30dp', textStyle='bold', gravity='center', minWidth='30dp', paddingStart='9dp', paddingEnd='9dp', background='@drawable/tag')
word = lambda **k: text('word', 'ink', '30dp', textStyle='bold', **k)
mean = text('mean', 'accent', '17dp', maxLines='2', layout_marginTop='2dp')
use = lambda **k: text('use', 'ink', '15dp', **k)
setname = lambda **k: text('setname', 'soft', '13dp', '0dp', singleLine='true', ellipsize='end', **GROW, **k)
def icon(id, res, says): return el('ImageView', '34dp', '36dp', id='@+id/' + id, src='@drawable/' + res, padding='7dp', contentDescription=says, background='@drawable/press')
icons = [icon('undo', 'ic_undo', 'Undo, last word not known'), icon('quiz', 'ic_eye', 'Hide meanings'), icon('next', 'ic_next', 'Next set')]
def disc(id, res, bg, says, **k): return el('ImageView', '42dp', '42dp', id='@+id/' + id, src='@drawable/' + res, padding='11dp', background='@drawable/' + bg, contentDescription=says, **k)
def pill(id, words, bg, color, w='0dp', **k): return text(id, color, '15dp', w, '42dp', text=words, textStyle='bold', gravity='center', maxLines='1', background='@drawable/' + bg, **k)
discs = [disc('no', 'ic_x', 'disc_quiet', 'Not yet'), disc('yes', 'ic_check', 'disc_main', 'Know it', layout_marginStart='8dp')]
def pills(): return [pill('show', 'Show meaning', 'pill_main', 'on_accent', layout_weight='2'), pill('no', 'Not yet', 'pill_quiet', 'ink', layout_weight='1'), pill('yes', 'Know it', 'pill_main', 'on_accent', layout_weight='1', layout_marginStart='8dp')]
show = lambda words='Show': pill('show', words, 'pill_main', 'on_accent', **GROW)
progress = '<ProgressBar style="@android:style/Widget.ProgressBar.Horizontal" %s />' % attrs(layout_width=MP, layout_height='8dp', id='@+id/progress', progressDrawable='@drawable/progress', layout_marginTop='10dp', layout_marginBottom='10dp')
box = lambda *kids, **k: col(*kids, background='@drawable/box', gravity='center_vertical', paddingStart='12dp', paddingEnd='12dp', paddingTop='8dp', paddingBottom='8dp', **k)
def root(pad, *kids, make=col): return make(MP, MP, *kids, ns=True, id='@android:id/background', background='@drawable/ground', padding=pad)
head = row(MP, '36dp', tag, setname(layout_marginStart='8dp'), *icons)
count = text('count', 'soft', '13dp', WC, layout_marginEnd='10dp')

put('layout/card_small.xml', root('@dimen/pad_small', word(), mean, use(layout_marginTop='4dp'), gap(MP, '0dp', **GROW), row(MP, '42dp', tag, show(), slack, *discs)))
put('layout/card_flat.xml', root('12dp', col('0dp', WC, word(), mean, layout_marginStart='4dp', **GROW), row('100dp', '42dp', show(), slack, *discs), make=row))
put('layout/card_wide.xml', root('16dp', head, el('LinearLayout', MP, '0dp', col('0dp', MP, word(), mean, **GROW), box('0dp', MP, use(), layout_marginStart='12dp', layout_marginBottom='8dp', **GROW), orientation='horizontal', baselineAligned='false', **GROW), row(MP, '42dp', count, *pills())))
put('layout/card_large.xml', root('16dp', head, word(layout_marginTop='4dp'), mean, box(MP, '0dp', text('label', 'soft', '13dp', text='How to use it'), use(layout_marginTop='4dp'), layout_marginTop='10dp', **GROW), progress, row(MP, '42dp', count, *pills())))
put('layout/card_tall.xml', root('12dp', row(MP, '36dp', setname(), *icons), row(MP, '30dp', tag, gap(**GROW), text('count', 'soft', '13dp', WC)), word(layout_marginTop='4dp'), mean, box(MP, '0dp', use(), layout_marginTop='8dp', **GROW), progress, row(MP, '42dp', show('Show meaning'), slack, *discs)))

card = col(MP, WC, head.replace('android:id="@+id/setname"', 'android:id="@+id/pick" android:background="@drawable/press"').replace('android:textSize="13dp"', 'android:textSize="14sp"'),
  text('word', 'ink', '34sp', textStyle='bold', layout_marginTop='14dp', textIsSelectable='true'), text('mean', 'accent', '20sp', layout_marginTop='4dp'),
  box(MP, WC, text('label', 'soft', '14sp', text='How to use it'), text('use', 'ink', '18sp', layout_marginTop='4dp'), layout_marginTop='14dp', minHeight='96dp'),
  progress, text('count', 'soft', '14sp', layout_marginBottom='14dp'), row(MP, WC, *[p.replace('"42dp"', '"52dp"').replace('15dp', '16sp') for p in pills()]), background='@drawable/ground_app', padding='18dp')
big = lambda x: x.replace('"42dp"', '"52dp"').replace('15dp', '16sp')
words = col(MP, WC, card,
  text('home', 'page_ink', '20sp', text='On your Home screen', textStyle='bold', layout_marginTop='28dp'),
  text('hint', 'page_soft', '16sp', text='@string/hint', layout_marginTop='6dp', lineSpacingMultiplier='1.15'),
  big(pill('add', 'Add the widget', 'pill_page', 'white', MP, layout_marginTop='14dp')),
  text('site', 'page_link', '16sp', text='Open the MUET Writing Kit website', gravity='center', minHeight='48dp', layout_marginTop='12dp', background='@drawable/press'),
  text('version', 'page_soft', '14sp', gravity='center', minHeight='48dp', background='@drawable/press'), id='@+id/page_words')
def tab(id, words): return text('tab_' + id, 'tab_ink', '16sp', '0dp', '48dp', text=words, textStyle='bold', gravity='center', background='@drawable/tab', layout_weight='1')
put('layout/main.xml', col(MP, MP,
  row(MP, WC, tab('words', 'Words'), tab('tips', 'Tips'), tab('practice', 'Practice'), paddingStart='16dp', paddingEnd='16dp', paddingTop='8dp', paddingBottom='4dp'),
  el('ScrollView', MP, '0dp', el('FrameLayout', MP, WC, words, col(MP, WC, id='@+id/page_tips', visibility='gone'), col(MP, WC, id='@+id/page_practice', visibility='gone'), padding='20dp'), id='@+id/scroll', layout_weight='1', fillViewport='true'),
  ns=True, fitsSystemWindows='true', background='@color/page'))
put('color/tab_ink.xml', '<selector %s><item android:state_selected="true" android:color="@color/white" /><item android:color="@color/page_ink" /></selector>' % NS)
put('drawable/tab.xml', '<selector %s><item android:state_selected="true"><shape><solid android:color="#5B3FA8" /><corners android:radius="99dp" /></shape></item><item android:drawable="@drawable/press" /></selector>' % NS)

def shape(name, color=None, radius=None, stroke=None, oval=False, d='drawable'):
    put(d + '/%s.xml' % name, '<shape %s android:shape="%s">%s%s%s</shape>' % (NS, 'oval' if oval else 'rectangle', '<solid android:color="%s" />' % (color or '@android:color/transparent'), '<corners android:radius="%s" />' % radius if radius else '', '<stroke android:width="1dp" android:color="%s" />' % stroke if stroke else ''))
shape('ground', '@color/ground', '24dp'); shape('ground', '@color/ground', '@android:dimen/system_app_widget_background_radius', d='drawable-v31')
shape('ground_app', '@color/ground', '24dp'); shape('box', '@color/box', '16dp'); shape('tag', '@color/accent', '10dp')
def ripple(name, inner): put('drawable/%s.xml' % name, '<ripple %s android:color="#40FFFFFF"><item><shape android:shape="%s"><solid android:color="%s" />%s%s</shape></item></ripple>' % ((NS,) + inner))
r = '<corners android:radius="99dp" />'
ripple('disc_quiet', ('oval', '@color/track', '', '')); ripple('disc_main', ('oval', '@color/accent', '', ''))
ripple('pill_main', ('rectangle', '@color/accent', r, '')); ripple('pill_quiet', ('rectangle', '@android:color/transparent', r, '<stroke android:width="1dp" android:color="@color/line" />')); ripple('pill_page', ('rectangle', '#5B3FA8', r, ''))
put('drawable/press.xml', '<ripple %s android:color="#40808080"><item android:id="@android:id/mask"><shape android:shape="rectangle"><solid android:color="#FFF" /><corners android:radius="18dp" /></shape></item></ripple>' % NS)
bar = lambda c: '<shape><solid android:color="@color/%s" /><corners android:radius="4dp" /></shape>' % c
put('drawable/progress.xml', '<layer-list %s><item android:id="@android:id/background">%s</item><item android:id="@android:id/progress"><scale android:scaleWidth="100%%" android:scaleGravity="start">%s</scale></item></layer-list>' % (NS, bar('track'), bar('accent')))
def vector(name, path, color='@color/ink', width='2.2'): put('drawable/%s.xml' % name, '<vector %s android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:pathData="%s" android:strokeColor="%s" android:strokeWidth="%s" android:strokeLineCap="round" android:strokeLineJoin="round" /></vector>' % (NS, path, color, width))
vector('ic_x', 'M6 6L18 18M18 6L6 18', width='2.8'); vector('ic_check', 'M4.5 12.5L10 18L20 6.5', '@color/on_accent', '2.8'); vector('ic_arrow', 'M4 12L20 12M13.5 5.5L20 12L13.5 18.5', '@color/on_accent', '2.8')
vector('ic_next', 'M9 5L16 12L9 19'); vector('ic_undo', 'M9 5L4 10L9 15M4 10L14 10C17.5 10 20 12.2 20 15.5L20 18')
eye = 'M2.5 12C4.5 8 8 6 12 6C16 6 19.5 8 21.5 12C19.5 16 16 18 12 18C8 18 4.5 16 2.5 12ZM15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12Z'
vector('ic_eye', eye); vector('ic_eye_off', eye + 'M4 3L20 21'); vector('ic_restart', 'M5 5L5 10L10 10M5.5 10A8 8 0 1 1 4 13.5', width='2.6')
put('drawable/ic_front.xml', '<vector %s android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:fillColor="#7A62BD" android:pathData="M42 32h32a6 6 0 0 1 6 6v32a6 6 0 0 1 -6 6h-32a6 6 0 0 1 -6 -6v-32a6 6 0 0 1 6 -6z" /><path android:fillColor="#FFFFFF" android:pathData="M34 38h34a6 6 0 0 1 6 6v28a6 6 0 0 1 -6 6h-34a6 6 0 0 1 -6 -6v-28a6 6 0 0 1 6 -6z" /><path android:strokeColor="#2F2060" android:strokeWidth="4" android:strokeLineCap="round" android:pathData="M37 50L56 50" /><path android:strokeColor="#E0A030" android:strokeWidth="5.5" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="M42 63.5L48.5 70L62 57" /></vector>' % NS)
put('mipmap-anydpi-v26/ic_launcher.xml', '<adaptive-icon %s><background android:drawable="@color/icon_ground" /><foreground android:drawable="@drawable/ic_front" /></adaptive-icon>' % NS)
def colors(d, **k): put(d + '/colors.xml', '<resources>\n' + '\n'.join('    <color name="%s">%s</color>' % x for x in k.items()) + '\n</resources>')
colors('values', ground='#5B3FA8', ink='#FFFFFF', soft='#DCD3F2', box='#472F88', line='#A794D6', accent='#FFD58A', on_accent='#2F2060', track='#7A62BD', page='#F7F5FC', page_ink='#231A45', page_soft='#574D78', page_link='#5B3FA8', card='#FFFFFF', card_line='#D8D0EC', right='#1E7B45', wrong='#B3372F', white='#FFFFFF', icon_ground='#5B3FA8')
colors('values-night', ground='#2F2060', soft='#C6BDDF', box='#221547', line='#7F70B0', track='#51418A', page='#14101F', page_ink='#F3EFFF', page_soft='#BDB3D6', page_link='#C9B8FF', card='#211A33', card_line='#4A3F6B', right='#7FD8A0', wrong='#FF9C92')
put('values/dimens.xml', '<resources><dimen name="pad_small">14dp</dimen></resources>')
put('values/strings.xml', '''<resources>
    <string name="app_name">MUET Word Cards</string>
    <string name="about">One MUET word, its Chinese meaning and how to use it</string>
    <string name="by_hand">Touch and hold your Home screen, tap Widgets, and find MUET Word Cards.</string>
    <string name="hint">Tap the button to add the flashcard widget. If nothing happens, touch and hold your Home screen, tap Widgets, and find MUET Word Cards. Then hold the widget and drag its edges to resize it.</string>
</resources>''')
put('values/styles.xml', '<resources><style name="AppTheme" parent="android:Theme.Material.Light.NoActionBar"><item name="android:statusBarColor">@color/page</item><item name="android:navigationBarColor">@color/page</item><item name="android:windowLightStatusBar">true</item><item name="android:colorAccent">#5B3FA8</item></style></resources>')
put('values-night/styles.xml', '<resources><style name="AppTheme" parent="android:Theme.Material.NoActionBar"><item name="android:statusBarColor">@color/page</item><item name="android:navigationBarColor">@color/page</item><item name="android:colorAccent">#C9B8FF</item></style></resources>')
put('xml/card_widget.xml', '<appwidget-provider %s %s />' % (NS, attrs(minWidth='250dp', minHeight='150dp', targetCellWidth='4', targetCellHeight='2', minResizeWidth='120dp', minResizeHeight='90dp', resizeMode='horizontal|vertical', widgetCategory='home_screen', updatePeriodMillis='86400000', initialLayout='@layout/card_wide', previewLayout='@layout/card_wide', description='@string/about')))
