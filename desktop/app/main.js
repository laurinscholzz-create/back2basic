const { app, BrowserWindow, Menu, ipcMain, shell } = require('electron');
const path = require('path');

const AGENT = `BackToBasic/${app.getVersion()} (Desktop)`;
const MAX_BYTES = 5_000_000;
let win;

const isWeb = (url) => {
  try { return ['http:', 'https:'].includes(new URL(url).protocol); } catch { return false; }
};

function decode(buffer, contentType) {
  const head = buffer.subarray(0, 1024).toString('latin1');
  const charset = (/charset=["']?([\w-]+)/i.exec(contentType || '') || /encoding=["']([\w-]+)/i.exec(head)
    || /charset=["']?([\w-]+)/i.exec(head) || [])[1] || 'utf-8';
  try { return new TextDecoder(charset).decode(buffer); } catch { return buffer.toString('utf8'); }
}

// Feeds und Artikel werden hier geladen, weil die Oberfläche selbst keinen Netzzugriff hat.
ipcMain.handle('laden', async (_event, url) => {
  if (!isWeb(url)) throw new Error('Adresse nicht erlaubt');
  const res = await fetch(url, { headers: { 'User-Agent': AGENT }, signal: AbortSignal.timeout(12000) });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  const chunks = [];
  let size = 0;
  for await (const chunk of res.body) {
    chunks.push(chunk);
    size += chunk.length;
    if (size > MAX_BYTES) break;
  }
  return decode(Buffer.concat(chunks), res.headers.get('content-type'));
});

ipcMain.handle('oeffnen', (_event, url) => { if (isWeb(url)) return shell.openExternal(url); });

function createWindow() {
  win = new BrowserWindow({
    width: 1280, height: 820, minWidth: 860, minHeight: 560,
    title: 'Back to Basic',
    backgroundColor: '#0b0a09',
    titleBarStyle: 'hiddenInset',
    webPreferences: { preload: path.join(__dirname, 'preload.js'), sandbox: true, contextIsolation: true },
  });
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (event) => event.preventDefault());
  win.loadFile(path.join(__dirname, 'index.html'));
  win.on('closed', () => { win = null; });
}

function send(befehl) { if (win) win.webContents.send('befehl', befehl); }

function buildMenu() {
  const go = (label, key, befehl) => ({ label, accelerator: key, click: () => send(befehl) });
  Menu.setApplicationMenu(Menu.buildFromTemplate([
    { label: 'Back to Basic', submenu: [
      { role: 'about', label: 'Über Back to Basic' }, { type: 'separator' },
      { role: 'hide', label: 'Ausblenden' }, { role: 'hideOthers', label: 'Andere ausblenden' }, { type: 'separator' },
      { role: 'quit', label: 'Beenden' }] },
    { label: 'Bearbeiten', submenu: [
      { role: 'undo', label: 'Widerrufen' }, { role: 'redo', label: 'Wiederholen' }, { type: 'separator' },
      { role: 'cut', label: 'Ausschneiden' }, { role: 'copy', label: 'Kopieren' },
      { role: 'paste', label: 'Einsetzen' }, { role: 'selectAll', label: 'Alles auswählen' }] },
    { label: 'Ansicht', submenu: [
      go('Feed', 'CmdOrCtrl+1', 'feed'), go('Themen', 'CmdOrCtrl+2', 'themen'), go('Notizen', 'CmdOrCtrl+3', 'notizen'),
      { type: 'separator' }, go('Neu laden', 'CmdOrCtrl+R', 'laden'), { type: 'separator' },
      { role: 'zoomIn', label: 'Größer', accelerator: 'CmdOrCtrl+Plus' }, { role: 'zoomOut', label: 'Kleiner' },
      { role: 'resetZoom', label: 'Normale Größe' }, { role: 'togglefullscreen', label: 'Vollbild' }] },
    { label: 'Fenster', submenu: [
      { role: 'minimize', label: 'Im Dock ablegen' }, { role: 'close', label: 'Schließen' }] },
  ]));
}

app.whenReady().then(() => {
  app.setAboutPanelOptions({ applicationName: 'Back to Basic', applicationVersion: app.getVersion(), version: '', copyright: 'Gib der Zeit die Würde zurück.' });
  buildMenu();
  createWindow();
  app.on('activate', () => { if (!win) createWindow(); });
});
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
