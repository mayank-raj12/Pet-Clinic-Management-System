const output = document.getElementById('output');

function show(text, isError) {
  const line = document.createElement('div');
  line.textContent = (isError ? 'ERROR: ' : '') + text;
  if (isError) line.className = 'error';
  output.appendChild(line);
  output.scrollTop = output.scrollHeight;
}

// Tabs
document.querySelectorAll('.tab-btn').forEach(function (btn) {
  btn.addEventListener('click', function () {
    document.querySelectorAll('.tab-btn').forEach(function (b) { b.classList.remove('active'); });
    document.querySelectorAll('.tab').forEach(function (t) { t.classList.remove('active'); });
    btn.classList.add('active');
    document.getElementById(btn.dataset.tab).classList.add('active');
  });
});

// Every form sends its data to the Java server and shows the reply
document.querySelectorAll('form[data-action]').forEach(function (form) {
  form.addEventListener('submit', async function (event) {
    event.preventDefault();
    try {
      const response = await fetch('/api/' + form.dataset.action, {
        method: 'POST',
        body: new URLSearchParams(new FormData(form))
      });
      const text = await response.text();
      show(text, !response.ok);
      if (response.ok && form.hasAttribute('data-reset')) form.reset();
    } catch (err) {
      show('Cannot reach the Java server. Is PetClinicWeb running?', true);
    }
  });
});

document.getElementById('clear').addEventListener('click', function () {
  output.textContent = '';
});

// Default the appointment date to tomorrow
const tomorrow = new Date();
tomorrow.setDate(tomorrow.getDate() + 1);
document.getElementById('date').value = tomorrow.toISOString().slice(0, 10);

// If the page was not opened through the Java server, the doctor list is empty
const doctorSelect = document.getElementById('doctor');
if (doctorSelect.options.length === 0) {
  const option = document.createElement('option');
  option.textContent = 'Open http://localhost:8080 (run java PetClinicWeb)';
  option.value = '';
  doctorSelect.appendChild(option);
}
