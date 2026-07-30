const http = require('http');

const data = JSON.stringify({
  doctorId: "99999999-9999-9999-9999-999999999999",
  appointmentDate: "2026-08-01",
  startTime: "10:30:00",
  type: "IN_PERSON",
  reason: "Test Appointment Booking"
});

const req = http.request({
  hostname: 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com',
  port: 80,
  path: '/api/v1/appointments',
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Content-Length': data.length
  }
}, (res) => {
  let body = '';
  res.on('data', chunk => body += chunk);
  res.on('end', () => console.log('Booking Response Status:', res.statusCode, body));
});

req.on('error', e => console.error(e));
req.write(data);
req.end();
