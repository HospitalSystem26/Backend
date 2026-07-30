const http = require('http');

const host = 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';

function loginAdmin() {
  const data = JSON.stringify({ email: "admin@hospital.com", password: "Password123!" });
  console.log('1. Logging in admin@hospital.com...');
  const req = http.request({
    hostname: host, port: 80, path: '/auth/login', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const token = parsed.accessToken || (parsed.data ? parsed.data.token : null);
      console.log('Login status:', res.statusCode, 'Token obtained:', !!token);
      if (token) {
        getDoctorsAndBook(token);
      }
    });
  });
  req.write(data);
  req.end();
}

function getDoctorsAndBook(token) {
  console.log('2. Fetching live doctors from EKS doctor-service...');
  const req = http.request({
    hostname: host, port: 80, path: '/api/v1/doctors?page=0&size=10', method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const doctors = (parsed.data && parsed.data.content) ? parsed.data.content : [];
      console.log('Live Doctors Count:', doctors.length);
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
    appointmentDate: "2026-08-10",
    startTime: "10:30:00",
    type: "IN_PERSON",
    reason: "Live EKS Cluster Appointment Booking Verification"
  });

  console.log('3. Booking appointment on EKS cluster for 10:30:00 AM on 2026-08-10...');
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
      console.log('🎉 LIVE APPOINTMENT BOOKING STATUS CODE:', res.statusCode);
      console.log('🎉 APPOINTMENT RESPONSE PAYLOAD:', body);
      console.log('====================================================');
    });
  });
  req.write(data);
  req.end();
}

loginAdmin();
