import os, re, html, pathlib, sys
here = pathlib.Path(__file__).resolve().parent
t = (here / 'manual.html.tpl').read_text(encoding='utf-8')
# docs/ sits in the SDK project; TRAFFICMASK_EXAMPLES overrides the path of the examples.
base = pathlib.Path(os.environ.get('TRAFFICMASK_EXAMPLES', here.parents[1] / 'examples' / 'src' / 'main'))
def inc(m):
    src = (base / m.group(1)).read_text(encoding='utf-8')
    src = re.sub(r'^package demo;\n\n', '', src)
    return html.escape(src.rstrip('\n'), quote=False)
out = re.sub(r'@@FILE:([^@]+)@@', inc, t)
assert '@@' not in out
dst = pathlib.Path(sys.argv[1])
dst.write_text(out, encoding='utf-8')
print(dst, len(out.encode()), 'bytes')
