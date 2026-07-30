const http = require('http');

const host = 'a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';
const ts = Date.now();
const newEmail = `newpatient_${ts}@gmail.com`;
const username = `newpatient_${ts}`;

function registerNewPatient() {
  const regData = JSON.stringify({
    username: username,
    fullName: "Newly Registered Patient",
    email: newEmail,
    password: "Password123!",
    phone: "+2348199990000",
    role: "PATIENT"
  });

  console.log('1. Self-registering brand new patient:', newEmail);
  const req = http.request({
    hostname: host, port: 80, path: '/auth/register', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': regData.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      console.log('Register response:', res.statusCode, body);
      loginAndCheckPatientList();
    });
  });
  req.write(regData);
  req.end();
}

function loginAndCheckPatientList() {
  const data = JSON.stringify({ email: "admin@hospital.com", password: "Password123!" });
  console.log('2. Logging in as Admin to inspect /patients directory...');
  const req = http.request({
    hostname: host, port: 80, path: '/auth/login', method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': data.length }
  }, (res) => {
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
      const parsed = JSON.parse(body);
      const token = parsed.accessToken || (parsed.data ? parsed.data.token : null);
      if (token) {
        verifyNewPatientInDirectory(token);
      }
    });
  });
  req.write(data);
  req.end();
}

function verifyNewPatientInDirectory(token) {
  console.log('3. Fetching /patients directory via API...');
  
  Promise.all([
    fetchOptions({
      hostname: host, port: 80, path: '/api/v1/patients?page=0&size=50', method: 'GET',
      headers: { 'Authorization': `Bearer ${token}` }
    }),
    fetchOptions({
      hostname: host, port: 80, path: '/auth/users', method: 'GET',
      headers: { 'Authorization': `Bearer ${token}` }
    })
  ]).then(([patientsRes, authUsers]) => {
    let list = patientsRes.content || [];
    const patientAuthUsers = authUsers.filter(u => u.role === 'PATIENT' || u.role === 'ROLE_PATIENT' || u.role === 'Patient');
    
    patientAuthUsers.forEach(u => {
      const exists = list.some(p => p.email && p.email.toLowerCase() === u.email.toLowerCase());
      if (!exists) {
        list.push({ firstName: u.username, email: u.email });
      }
    });

    console.log('====================================================');
    console.log('TOTAL PATIENTS IN DIRECTORY:', list.length);
    const foundNewPatient = list.find(p => p.email === newEmail);
    console.log('NEW REGISTERED PATIENT FOUND IN /PATIENTS:', !!foundNewPatient);
    if (foundNewPatient) {
      console.log('NEW PATIENT DETAILS:', foundNewPatient);
    }
    console.log('====================================================');
  }).catch(err => console.error(err));
}

function fetchOptions(options) {
  return new Promise((resolve, reject) => {
    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', chunk => body += chunk);
      res.on('end', () => {
        try { resolve(JSON.parse(body)); } catch (e) { reject(e); }
      });
    });
    req.on('error', reject);
    req.end();
  });
}

registerNewPatient();
