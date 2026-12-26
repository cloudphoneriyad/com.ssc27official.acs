#!/usr/bin/env python3
"""Static release validation for ACS SSC27Official hybrid Android/web project."""
from __future__ import annotations
import json, re, shutil, subprocess, sys, tempfile
from html.parser import HTMLParser
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]; WEB=ROOT/'web'; ANDROID=ROOT/'android'
class ScriptCollector(HTMLParser):
    def __init__(self): super().__init__(convert_charrefs=False); self.scripts=[]; self.active=False; self.buf=[]
    def handle_starttag(self, tag, attrs):
        if tag.lower()=='script': self.active=True; self.buf=[]
    def handle_data(self, data):
        if self.active: self.buf.append(data)
    def handle_endtag(self, tag):
        if tag.lower()=='script' and self.active: self.scripts.append(''.join(self.buf)); self.active=False; self.buf=[]
def fail(message): raise SystemExit('VALIDATION ERROR: '+message)
def luminance(color):
    v=[int(color[i:i+2],16)/255 for i in (1,3,5)]
    v=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in v]
    return .2126*v[0]+.7152*v[1]+.0722*v[2]
def contrast(a,b):
    hi,lo=sorted((luminance(a),luminance(b)),reverse=True); return (hi+.05)/(lo+.05)
def validate_db(html):
    result=[]
    for name in ('FRB_DB','ACADEMIC_DB'):
        m=re.search(rf'const\s+{name}\s*=\s*(\{{.*?\}});',html,re.S)
        if not m: fail(f'Could not locate {name}')
        try: db=json.loads(m.group(1))
        except Exception as e: fail(f'{name} invalid JSON: {e}')
        classes=db.get('classes'); subjects=db.get('subjects')
        if not isinstance(classes,list) or not isinstance(subjects,dict): fail(f'{name} database structure invalid')
        for i,item in enumerate(classes):
            if not isinstance(item,dict) or not item.get('title') or not str(item.get('url','')).startswith('https://'):
                fail(f'{name} class record {i} missing title or HTTPS URL')
        result.append(len(classes))
    return result

def validate_design(html,css):
    marker='/* ACS Material 3 Expressive theme — visual redesign v1.2.0.'
    if marker not in html: fail('ACS M3 Expressive semantic theme marker missing')
    design=html.split(marker,1)[1]
    dark=design.split('html[data-theme="light"]',1)[0]
    tail=design.split('html[data-theme="light"]',1)
    if len(tail)<2: fail('Light color scheme missing')
    light=tail[1].split('/* M3 surface hierarchy',1)[0]
    roles=('--primary','--on-primary','--primary-container','--on-primary-container','--secondary','--on-secondary','--secondary-container','--on-secondary-container','--tertiary','--on-tertiary','--tertiary-container','--on-tertiary-container','--surface-container-low','--surface-container-high','--surface-container-highest','--outline-variant')
    for role in roles:
        if role not in dark or role not in light: fail(f'Material semantic role {role} absent in light or dark')
    def color(block,role):
        m=re.search(re.escape(role)+r'\s*:\s*(#[0-9a-fA-F]{6})',block)
        if not m: fail(f'{role} must have a six-digit color')
        return m.group(1)
    pairs=[]
    for scheme,block in (('dark',dark),('light',light)):
        for fg,bg in (('--on-primary','--primary'),('--on-primary-container','--primary-container'),('--on-secondary','--secondary'),('--on-secondary-container','--secondary-container'),('--on-tertiary','--tertiary'),('--on-tertiary-container','--tertiary-container')):
            pairs.append((f'{scheme} {fg}',color(block,fg),color(block,bg)))
    for label,fg,bg in pairs:
        ratio=contrast(fg,bg)
        if ratio<4.5: fail(f'{label} contrast below 4.5:1 ({ratio:.2f})')
    if 'var(--primary-container) 0%' not in html or 'var(--secondary-container) 54%' not in html or 'var(--tertiary-container) 100%' not in html:
        fail('Expressive hero must use ACS primary/secondary/tertiary containers')
    if any(x in html+css for x in ('#244f37','#1b3b2a')): fail('Legacy forest-green hero tokens found')
    if '@media (prefers-reduced-motion: reduce)' not in css: fail('Reduced-motion CSS support missing')
    for selector in ('.nav-item.active','.course-card.academic','.subject-card','.chapter-card.is-open','.player-slide-card','.player-part-row.active','.watch-button','.resume-card','.course-index-note','.global-search-field','.settings-grid','.bottom-nav'):
        if selector not in css: fail(f'M3 screen/component rule missing: {selector}')
    for seed in ('#F0A020','#F04050','#0090E0'):
        if seed not in html: fail(f'ACS brand source seed {seed} not documented')
    if 'data-color-source="acs"' not in html: fail('ACS scheme is not default')
    if 'css/m3-expressive-system.css' not in html: fail('Shared external M3 responsive stylesheet not linked')
    for screen_marker in ('function renderGlobalSearchResults','function renderSaved','function renderHistory','function renderSettings','function renderHome','function renderCourses'):
        if screen_marker not in html: fail(f'Expected learning screen is missing: {screen_marker}')
    for feature in ('toggleBookmark','recordWatch','completedKeys','toggleCompleted',"action==='courses'","action==='toggle-contrast'","action==='toggle-motion'","action==='share-class'"):
        if feature not in html: fail(f'Expected student feature is missing: {feature}')

def main():
    html_path=WEB/'index.html'; css_path=WEB/'css/m3-expressive-system.css'
    if not html_path.is_file() or not css_path.is_file(): fail('Shared HTML or M3 stylesheet is missing')
    html=html_path.read_text(encoding='utf-8'); css=css_path.read_text(encoding='utf-8')
    if 'Google Sans Flex' not in html or 'ACS Bengali' not in html: fail('Google Sans Flex / ACS Bengali font declarations missing')
    if not re.search(r'font-family:\s*"Google Sans Flex"[\s\S]{0,300}?font-weight:\s*100\s+1000',html): fail('Google Sans Flex variable weight declaration missing')
    if not re.search(r'font-family:\s*"ACS Bengali"[\s\S]{0,320}?unicode-range:\s*U\+0964-0965,\s*U\+0980-09FF',html): fail('Bengali font must be scoped to Bengali Unicode')
    if 'SSC27Android.contentLoaded' not in html: fail('Update rollback load acknowledgement missing')
    validate_design(html,css)
    manager=(ANDROID/'app/src/main/java/com/ssc27official/acs/ContentUpdateManager.java').read_text(encoding='utf-8')
    gradle=(ANDROID/'app/build.gradle').read_text(encoding='utf-8')
    publisher=(ROOT/'scripts/build_content_release.py').read_text(encoding='utf-8')
    for label,source in (('updater',manager),('Gradle',gradle),('publisher',publisher)):
        if 'acs_bengali.ttf' not in source: fail(f'{label} must use neutral ACS Bengali asset name')
    if 'BUNDLED_VERSION = "1.2.0"' not in manager: fail('Bundled content version must be 1.2.0')
    if 'versionCode 15' not in gradle or "versionName '1.2.0'" not in gradle: fail('Android version must be 1.2.0 / code 15')
    if 'default=15)' not in publisher: fail('Content publisher minimum app version default must be 15')
    collector=ScriptCollector(); collector.feed(html)
    node=shutil.which('node')
    if not node: fail('Node.js required for inline JavaScript syntax validation')
    for i,script in enumerate(collector.scripts,1):
        if not script.strip(): continue
        with tempfile.NamedTemporaryFile('w',suffix='.js',encoding='utf-8',delete=False) as f: f.write(script); name=f.name
        result=subprocess.run([node,'--check',name],capture_output=True,text=True); Path(name).unlink(missing_ok=True)
        if result.returncode: fail(f'Inline JavaScript {i} syntax error: {result.stderr}')
    frb,academic=validate_db(html)
    if frb+academic != 356: fail(f'Expected 356 preserved class records, found {frb+academic}')
    content=json.loads((WEB/'content-version.json').read_text(encoding='utf-8'))
    if content.get('contentVersion')!='1.2.0': fail('Bundled HTML content version must be 1.2.0')
    for channel in ('stable','beta'):
        manifest=json.loads((ROOT/f'update/{channel}.json').read_text(encoding='utf-8'))
        if manifest.get('channel')!=channel or manifest.get('minimumAppVersionCode')!=15: fail(f'{channel} manifest channel/minimum app version incorrect')
    for xml in ANDROID.rglob('*.xml'):
        try: ET.parse(xml)
        except ET.ParseError as e: fail(f'Android XML invalid ({xml.relative_to(ROOT)}): {e}')
    print(f'PASS: M3E design rules; HTML/CSS; JS={len(collector.scripts)} blocks; FRB={frb}; Academic={academic}; total=356; app=1.2.0/15; content manifests; Android XML.')
if __name__=='__main__':
    try: raise SystemExit(main())
    except OSError as e: print(f'VALIDATION ERROR: {e}',file=sys.stderr); raise SystemExit(1)
