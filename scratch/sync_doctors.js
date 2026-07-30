const http = require('http');

function post(url, bodyData, token) {
  return new Promise((resolve, reject) => {
    const parsed = new URL(url);
    const data = JSON.stringify(bodyData);
    const req = http.request({
      hostname: parsed.hostname,
      port: parsed.port || 80,
      path: parsed.pathname + parsed.search,
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(data),
        ...(token ? { 'Authorization': `Bearer ${token}` } : {})
      }
    }, res => {
      let b = '';
      res.on('data', c => b += c);
      res.on('end', () => {
        try { resolve({ status: res.statusCode, body: JSON.parse(b) }); }
        catch { resolve({ status: res.statusCode, body: b }); }
      });
    });
    req.on('error', reject);
    req.write(data);
    req.end();
  });
}

function get(url, token) {
  return new Promise((resolve, reject) => {
    const parsed = new URL(url);
    const req = http.request({
      hostname: parsed.hostname,
      port: parsed.port || 80,
      path: parsed.pathname + parsed.search,
      method: 'GET',
      headers: token ? { 'Authorization': `Bearer ${token}` } : {}
    }, res => {
      let b = '';
      res.on('data', c => b += c);
      res.on('end', () => {
        try { resolve({ status: res.statusCode, body: JSON.parse(b) }); }
        catch { resolve({ status: res.statusCode, body: b }); }
      });
    });
    req.on('error', reject);
    req.end();
  });
}

async function main() {
  const host = 'http://a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';
  
  // Login as admin
  const loginRes = await post(`${host}/auth/login`, {
    email: 'adminuser@hospital.com',
    password: 'Password123!'
  });
  const token = loginRes.body?.accessToken || loginRes.body?.data?.token;
  if (!token) return console.error('Login failed');

  // Fetch all users
  const usersRes = await get(`${host}/auth/users`, token);
  const doctorUsers = (usersRes.body || []).filter(u => u.role === 'DOCTOR' || u.role === 'ROLE_DOCTOR');

  let idx = 1;
  for (const doc of doctorUsers) {
    const names = (doc.username || 'Doctor User').trim().split(/\s+/);
    const firstName = names[0] || 'Dr';
    const lastName = names.slice(1).join(' ') || 'Specialist';

    const reqBody = {
      userId: doc.id,
      firstName: firstName,
      lastName: lastName,
      email: doc.email,
      phoneNumber: `+1234567890${idx}`,
      gender: 'MALE',
      specialty: idx === 1 ? 'GENERAL_PRACTICE' : 'CARDIOLOGY',
      licenseNumber: `LIC-${doc.id.substring(0, 8).toUpperCase()}`,
      yearsOfExperience: 8 + idx,
      consultationFee: 150.00,
      slotDurationMinutes: 30,
      qualifications: 'MBBS, MD, FWACP',
      hospitalAffiliation: 'MediCore Central Hospital',
      consultationAddress: 'Suite 101, Main Building'
    };

    const createRes = await post(`${host}/api/v1/doctors`, reqBody, token);
    console.log(`Sync result for ${doc.username} (${doc.email}):`, createRes.status, createRes.body);
    idx++;
  }

  // Fetch final doctor list
  const listRes = await get(`${host}/api/v1/doctors`, token);
  console.log('Final doctor count in doctor_db:', listRes.body?.data?.content?.length);
  console.log('Doctors:', listRes.body?.data?.content?.map(d => ({ name: d.fullName, email: d.email, specialty: d.specialty })));
}

main().catch(console.error);
