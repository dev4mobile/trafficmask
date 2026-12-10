# Renders the flow diagram from the HTML manual (light theme) to flow.png for the Word document.
import pathlib, re, subprocess, sys
here = pathlib.Path(__file__).parent
html = (here.parent / 'trafficmask.html').read_text(encoding='utf-8')
svg = re.search(r'<svg class="dg".*?</svg>', html, re.S).group(0)
page = '''<!doctype html><html><meta charset="utf-8"><style>
:root{--fg:#18212B;--muted:#5A6573;--line:#BFC5CC;--surface:#FFFFFF;--accent:#1E5A73;--accent-soft:#E3EEF2}
body{margin:0;background:#fff}
.dg{display:block;width:1000px;height:auto;color:var(--fg)}
.dg text{font-family:"PingFang SC","Microsoft YaHei",sans-serif;font-size:12px;fill:currentColor}
.dg .t{font-size:15px;font-weight:700}.dg .s{font-size:12px;fill:var(--muted)}
.dg .m{font-family:Menlo,Consolas,monospace;font-size:13px}
.dg .box{fill:var(--surface);stroke:var(--line);stroke-width:1.5}.dg .hl{stroke:var(--accent);stroke-width:2}
.dg .zone{fill:var(--accent-soft);stroke:var(--accent);stroke-width:1.5}
.dg .ln{stroke:currentColor;stroke-width:1.5;fill:none}.dg .lnA{stroke:var(--accent);stroke-width:1.8;fill:none}
.dg .acc{fill:var(--accent);font-weight:500}.dg .ah{fill:currentColor}.dg .ahA{fill:var(--accent)}
</style><body>''' + svg + '</body></html>'
tmp = here / 'figure.tmp.html'
tmp.write_text(page, encoding='utf-8')
chrome = sys.argv[1] if len(sys.argv) > 1 else '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
subprocess.run([chrome, '--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=2',
                '--user-data-dir=' + str(here / '.chrome'), '--window-size=1000,262',
                '--screenshot=' + str(here / 'flow.png'), tmp.as_uri()], check=True, capture_output=True)
tmp.unlink()
print('wrote', here / 'flow.png')
