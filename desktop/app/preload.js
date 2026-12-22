const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('desktop', {
  laden: (url) => ipcRenderer.invoke('laden', url),
  oeffnen: (url) => ipcRenderer.invoke('oeffnen', url),
  beiBefehl: (fn) => ipcRenderer.on('befehl', (_event, befehl) => fn(befehl)),
});
