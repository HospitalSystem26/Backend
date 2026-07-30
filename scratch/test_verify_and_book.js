const http = require('http');

const host = 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';
const ts = Date.now();
const email = `patient_${ts}@hospital.com`;
const username = `patient_${ts}`;

function register() {
  const regData = JSON.stringify({
    username: username,
    fullName: "Test Patient",
    email: email,
    password: "Password123!",
    phone: "+12345678901",
    role: "PATIENT"
  });

  console.log('1. Registering Patient:', email);
  const req = http.request({
    hostname: host, port: 80, path: '/auth/register', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': regData.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      console.log('Register response:', res.statusCode);
      verifyOtp();
    });
  });
  req.write(regData);
  req.end();
}

function verifyOtp() {
  console.log('2. Verifying OTP...');
  const data = JSON.stringify({ email: email, otp: "123456" });
  const req = http.request({
    hostname: host, port: 80, path: '/auth/verify-otp', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      console.log('Verify OTP response:', res.statusCode, body);
      login();
    });
  });
  req.write(data);
  req.end();
}

function login() {
  const data = JSON.stringify({ email: email, password: "Password123!" });
  console.log('3. Logging in...');
  const req = http.request({
    hostname: host, port: 80, path: '/auth/login', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const token = (parsed.data && parsed.data.token) ? parsed.data.token : null;
      console.log('Login status:', res.statusCode, 'Token obtained:', !!token);
      if (token) getDoctor(token);
    });
  });
  req.write(data);
  req.end();
}

function getDoctor(token) {
  console.log('4. Fetching doctors...');
  const req = http.request({
    hostname: host, port: 80, path: '/api/v1/doctors?page=0&size=10', method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const doctors = (parsed.data && parsed.data.content) ? parsed.data.content : [];
      if (doctors.length > 0) {
        console.log('Selected Doctor:', doctors[0].fullName, 'ID:', doctors[0].id);
        bookAppointment(token, doctors[0].id);
      }
    });
  });
  req.end();
}

function bookAppointment(token, doctorId) {
  const data = JSON.stringify({
    doctorId: doctorId,
    appointmentDate: "2026-08-05",
    startTime: "10:30:00",
    type: "IN_PERSON",
    reason: "Routine Medical Checkup"
  });

  console.log('5. Booking appointment for 10:30:00 AM on 2026-08-05...');
  const req = http.request({
    hostname: host, port: 80, path: '/api/v1/appointments', method: 'POST',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json',
      'Content-Length': data.length
    }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      console.log('====================================================');
      console.log('LIVE APPOINTMENT BOOKING STATUS:', res.statusCode);
      console.log('RESPONSE PAYLOAD:', body);
      console.log('====================================================');
    });
  });
  req.write(data);
  req.end();
}

register();
