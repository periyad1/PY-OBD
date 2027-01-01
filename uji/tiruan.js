window.HP = new Proxy({}, { get: function (o, n) { return function () { var a = [].slice.call(arguments).join('\u0001'), x = new XMLHttpRequest();
  if (n === 'versi') return '0.2.7'; if (n === 'bahasa') return window.__bhs || 'id'; if (n === 'gelap') return !!window.__gelap;
  x.open('POST', '/HP/' + n, false); x.send(a); var r = x.responseText; return r === 'true' ? true : r === 'false' ? false : r; }; } });
window.__galat = []; window.addEventListener('error', function (e) { __galat.push(e.message + ' ' + e.filename + ':' + e.lineno); });
