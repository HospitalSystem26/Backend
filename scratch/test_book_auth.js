const http = require('http');

function login() {
  const data = JSON.stringify({ email: "chibuzodany@gmail.com", password: "Password123!" });
  const req = http.request({
    hostname: 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com',
    port: 80,
    path: '/auth/login',
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const token = parsed.data ? parsed.data.token : null;
      console.log('Login status:', res.statusCode, 'Token obtained:', !!token);
      if (token) getDoctorAndBook(token);
    });
  });
  req.write(data);
  req.end();
}

function getDoctorAndBook(token) {
  const req = http.request({
    hostname: 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com',
    port: 80,
    path: '/api/v1/doctors?page=0&size=1',
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const doctor = (parsed.data && parsed.data.content) ? parsed.data.content[0] : null;
      console.log('Fetched doctor:', doctor ? doctor.fullName : 'None', 'DoctorId:', doctor ? doctor.id : 'None');
      if (doctor) book(token, doctor.id);
    });
  });
  req.end();
}

function book(token, doctorId) {
  const data = JSON.stringify({
    doctorId: doctorId,
    appointmentDate: "2026-08-01",
    startTime: "10:30:00",
    type: "IN_PERSON",
    reason: "Routine Medical Consultation"
  });

  const req = http.request({
    hostname: 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com',
    port: 80,
    path: '/api/v1/appointments',
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json',
      'Content-Length': data.length
    }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => console.log('Final Appointment Booking Response:', res.statusCode, body));
  });
  req.write(data);
  req.end();
}

login();
