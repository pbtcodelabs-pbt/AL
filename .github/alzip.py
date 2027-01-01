# زپ کی جانچ: صرف app/، test/، settings.gradle اور .md؛ ورژن main سے آگے؛ چابی اور .github کبھی نہیں
import glob, io, os, re, sys, zipfile
def ver(s):
    m = re.search(r'AL#(\d{3})', s); return int(m[1]) if m else 0
def bad(m): print('::error::' + m); sys.exit(1)
zs = [z for z in glob.glob('**/*', recursive=True) if z.lower().endswith('.zip')]
if not zs: print('کوئی زپ نہیں، کام نہیں'); sys.exit(0)
if len(zs) != 1: bad(f'ایک زپ چاہیے، ملیں {len(zs)}')
z = zipfile.ZipFile(zs[0]); G = 'app/build.gradle'; files = {}
for n in z.namelist():
    p = n.replace('\\', '/')
    if p.endswith('/') or '__MACOSX' in p: continue
    if p.startswith('/') or '..' in p.split('/'): bad('غلط راستہ: ' + p)
    if re.fullmatch(r'(app/(build\.gradle|src/.+)|test/.+|settings\.gradle|[A-Z-]+\.md)', p): files[p] = z.read(n)
    else: print('چھوڑ دی:', p)
if G not in files: bad('زپ میں app/build.gradle (نیا ورژن) نہیں')
old, new = ver(open(G, encoding='utf-8').read()), ver(files[G].decode('utf-8', 'replace'))
if new <= old: bad(f'ورژن AL#{new:03d} پرانا ہے، موجودہ AL#{old:03d}')
for p, d in files.items():
    os.makedirs(os.path.dirname(p) or '.', exist_ok=True); open(p, 'wb').write(d)
print(f'AL#{new:03d}: {len(files)} فائلیں'); open(os.environ['GITHUB_OUTPUT'], 'a').write('ok=1\n')
