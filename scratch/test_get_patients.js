const http = require('http');

const host = 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';

function loginAdmin() {
  const data = JSON.stringify({ email: "admin@hospital.com", password: "Password123!" });
  const req = http.request({
    hostname: host, port: 80, path: '/auth/login', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const token = parsed.accessToken || (parsed.data ? parsed.data.token : null);
      if (token) getPatients(token);
    });
  });
  req.write(data);
  req.end();
}

function getPatients(token) {
  const req = http.request({
    hostname: host, port: 80, path: '/api/v1/patients?page=0&size=10', method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const patients = parsed.content || [];
      console.log('====================================================');
      console.log('LIVE PATIENTS COUNT:', patients.length, 'Total Elements:', parsed.totalElements);
      console.log('PATIENT NAMES:', patients.map(p => `${p.firstName} ${p.lastName} (${p.email})`));
      console.log('====================================================');
    });
  });
  req.end();
}

loginAdmin();
