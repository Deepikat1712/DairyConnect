(function () {
  // confirm dialogs: <form data-confirm="Are you sure?">
  document.addEventListener('submit', function (e) {
    var msg = e.target.getAttribute('data-confirm');
    if (msg && !window.confirm(msg)) e.preventDefault();
  });

  // mobile sidebar
  var toggle = document.getElementById('sideToggle');
  var side = document.querySelector('.side');
  if (toggle && side) toggle.addEventListener('click', function () { side.classList.toggle('open'); });

  // auto-dismiss success alerts
  document.querySelectorAll('.alert-success').forEach(function (a) {
    setTimeout(function () { a.classList.remove('show'); a.remove(); }, 6000);
  });

  // read-only map (OpenStreetMap + Leaflet)
  var view = document.getElementById('viewMap');
  if (view && window.L) {
    var lat = parseFloat(view.dataset.lat), lng = parseFloat(view.dataset.lng);
    var m = L.map(view).setView([lat, lng], 15);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(m);
    L.marker([lat, lng]).addTo(m);
  }

  // click-to-set map on the farmer profile
  var pick = document.getElementById('pickMap');
  if (pick && window.L) {
    var latIn = document.getElementById('latitude'), lngIn = document.getElementById('longitude');
    var start = [parseFloat(latIn.value) || 13.0827, parseFloat(lngIn.value) || 80.2707];
    var pm = L.map(pick).setView(start, latIn.value ? 15 : 10);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(pm);
    var marker = latIn.value ? L.marker(start).addTo(pm) : null;
    pm.on('click', function (ev) {
      latIn.value = ev.latlng.lat.toFixed(6);
      lngIn.value = ev.latlng.lng.toFixed(6);
      if (marker) marker.setLatLng(ev.latlng); else marker = L.marker(ev.latlng).addTo(pm);
    });
  }
})();

// live total on the farmer booking form (quantity x price per litre)
(function () {
  var q = document.getElementById('quantity'), out = document.getElementById('totalOut');
  if (!q || !out || !q.dataset.price) return;
  var price = parseFloat(q.dataset.price);
  function update() {
    var v = parseFloat(q.value) || 0;
    out.textContent = '\u20B9' + (v * price).toFixed(2);
  }
  q.addEventListener('input', update);
  update();
})();
