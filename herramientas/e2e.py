"""Prueba de punta a punta: web estática + API local + panel, en Chrome headless.

Uso (con la API corriendo en :8080 con ADMIN_USER/ADMIN_PASSWORD y una copia de la web
generada con SENTIRSE_API=http://localhost:8080 servida en :8000):
    ADMIN_USER=prueba ADMIN_PASSWORD=... python3 herramientas/e2e.py
"""
import asyncio, os
from playwright.async_api import async_playwright
WEB="http://localhost:8000"; API="http://localhost:8080"
async def main():
    async with async_playwright() as p:
        b = await p.chromium.launch(args=["--no-sandbox"])
        # 1) precio inicial en la web
        ctx = await b.new_context(viewport={"width":1280,"height":900})
        await ctx.route("https://wa.me/**", lambda r: r.abort()); await ctx.route("https://fonts.*/**", lambda r: r.abort())
        pg = await ctx.new_page(); await pg.goto(WEB+"/tratamientos.html"); await pg.wait_for_timeout(1200)
        antes = await pg.inner_text('#facial [data-precio-de="hilos-tensores"]')
        print("web antes:", antes.replace("\n"," | "))
        # 2) panel: entrar y editar
        panel = await ctx.new_page(); await panel.goto(API+"/panel")
        await panel.screenshot(path="/tmp/capturas/panel-entrar.png")
        await panel.fill('input[name=username]', os.environ.get('ADMIN_USER', 'doctora')); await panel.fill('input[name=password]', os.environ['ADMIN_PASSWORD'])
        await panel.click('button[type=submit]'); await panel.wait_for_url(API+"/panel")
        await panel.screenshot(path="/tmp/capturas/panel-inicio.png", full_page=False)
        await panel.goto(API+"/panel/tratamientos/hilos-tensores")
        await panel.fill('input[name=precio]', 'Bs 1.500')
        await panel.screenshot(path="/tmp/capturas/panel-editar.png")
        await panel.click('button:has-text("Guardar cambios")'); await panel.wait_for_url(API+"/panel")
        print("aviso panel:", await panel.inner_text('.aviso'))
        # 3) la web toma el precio nuevo (contexto nuevo, sin caché)
        ctx2 = await b.new_context(viewport={"width":1280,"height":900})
        await ctx2.route("https://wa.me/**", lambda r: r.abort()); await ctx2.route("https://fonts.*/**", lambda r: r.abort())
        pg2 = await ctx2.new_page(); await pg2.goto(WEB+"/tratamientos.html"); await pg2.wait_for_timeout(1500)
        print("web después:", (await pg2.inner_text('#facial [data-precio-de="hilos-tensores"]')).replace("\n"," | "))
        await pg2.click('#facial [data-ver="hilos-tensores"]'); await pg2.wait_for_timeout(300)
        print("detalle:", await pg2.inner_text('[data-d=precio]'), "| wa:", (await pg2.get_attribute('[data-d=wa]','href'))[-60:])
        await pg2.keyboard.press("Escape")
        # 4) reserva desde el carrito
        await pg2.click('#peso [data-agregar="tirse"]'); await pg2.click('.boton-reserva'); await pg2.wait_for_timeout(300)
        await pg2.fill('#form-reserva input[name=nombre]', 'Prueba Automática'); await pg2.fill('#form-reserva input[name=dia]', 'viernes')
        async with pg2.expect_popup() as pop: await pg2.click('#form-reserva button[type=submit]')
        popup = await pop.value; print("whatsapp abre:", popup.url[:70])
        await pg2.wait_for_timeout(800)
        await panel.goto(API+"/panel/reservas"); await panel.screenshot(path="/tmp/capturas/panel-reservas.png")
        print("reservas:", (await panel.inner_text('tbody')).replace("\n"," | ")[:200])
        await b.close()
asyncio.run(main())
