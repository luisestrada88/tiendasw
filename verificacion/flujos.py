"""Recorre los mismos flujos de uso en la versión 2012 y en la migrada, y guarda capturas.
Uso: python3 flujos.py URL_BASE CARPETA_SALIDA"""
import asyncio, sys, json, pathlib
from playwright.async_api import async_playwright

BASE, OUT = sys.argv[1].rstrip('/'), pathlib.Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
res = []

def fila(p, clave):
    return p.locator('table.tablaCreada > tbody > tr').filter(has=p.locator('span.txtClave', has_text=clave))

async def boton_en_fila(p, clave, boton):
    """Busca el artículo; en la versión 2026 puede estar en otra página del catálogo."""
    while await fila(p, clave).count() == 0:
        sig = p.locator('a:has-text("Siguiente")')
        if await sig.count() == 0:
            raise RuntimeError(f'no se encontró {clave}')
        await sig.click()
        await p.wait_for_load_state('networkidle')
    await fila(p, clave).locator(f'input[value="{boton}"]').click()

async def paso(p, nombre, nota=''):
    await p.wait_for_load_state('networkidle')
    await p.screenshot(path=str(OUT / f'{nombre}.png'), full_page=True)
    texto = await p.inner_text('body')
    imgs = await p.evaluate("[...document.images].filter(i=>i.closest('#left,.top,#right')).map(i=>[i.getAttribute('src'),i.naturalWidth>0])")
    rotas = [s for s, ok in imgs if not ok]
    res.append({'paso': nombre, 'url': p.url.split(';')[0].replace(BASE, ''), 'imagenes_rotas': rotas, 'nota': nota, 'texto': ' '.join(texto.split())[:4000]})

async def login(p, u, c):
    await p.goto(BASE + '/faces/login.xhtml')
    await p.fill('[id$="txtCve"]', u)
    await p.fill('[id$="txtPwd"]', c)
    await p.click('input[type=submit][value="Login"]')

async def main():
    async with async_playwright() as w:
        b = await w.chromium.launch()
        p = await (await b.new_context(viewport={'width': 1100, 'height': 900})).new_page()
        await p.goto(BASE + '/'); await paso(p, '01-inicio')
        await p.click('text=Consultar catálogo'); await paso(p, '02-catalogo-anonimo')
        await p.goto(BASE + '/faces/articuloEdicion.xhtml'); await paso(p, '03-edicion-sin-sesion')
        await login(p, 'admin', 'abc'); await paso(p, '04-login-validacion')
        await login(p, 'admin', '999999'); await paso(p, '05-login-incorrecto')
        await login(p, 'admin', '123456'); await paso(p, '06-login-admin')
        await p.click('text=Consultar catálogo'); await paso(p, '07-catalogo-admin')
        await boton_en_fila(p, 'SW00004', 'Modificar'); await paso(p, '08-modificar-form')
        await p.fill('[id$="txtExistencia"]', '25'); await p.fill('[id$="txtPrecio"]', '1999.5')
        await p.click('input[type=submit][value="Modificar"]'); await paso(p, '09-modificar-guardado')
        await p.click('input[type=submit][value="Agregar"]'); await paso(p, '10-alta-form')
        datos = {'txtClave': 'SW00099', 'txtNombre': 'Visual Studio Code', 'txtMarca': 'Microsoft', 'txtCategoria': 'Desarrollo',
                 'txtPrecio': '0.5', 'txtExistencia': '5', 'txtFecha': '2015-04-29', 'txtRequisitosHW': 'RAM: 1 GB',
                 'txtRequisitosSW': 'Windows, macOS o Linux', 'txtDescripcion': 'Editor de código fuente.'}
        for k, v in datos.items(): await p.fill(f'[id$="{k}"]', v)
        await p.click('input[type=submit][value="Agregar"]'); await paso(p, '11-alta-guardada')
        await boton_en_fila(p, 'SW00099', 'Eliminar'); await paso(p, '12-baja-form')
        await p.click('input[type=submit][value="Eliminar"]'); await paso(p, '13-baja-guardada')
        await p.click('a:has-text("Logout")'); await paso(p, '14-logout')
        await p.click('text=Consultar catálogo'); await paso(p, '15-catalogo-tras-logout')
        await b.close()
    (OUT / 'resultado.json').write_text(json.dumps(res, ensure_ascii=False, indent=1), encoding='utf8')
    for r in res: print(r['paso'], r['url'], 'rotas:', len(r['imagenes_rotas']))

asyncio.run(main())
