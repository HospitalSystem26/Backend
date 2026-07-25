const crypto = require('crypto');

function b64url(str) {
  return Buffer.from(str).toString('base64url');
}

const secret = Buffer.from('bXlIb3NwaXRhbEFwcDIwMjRTdXBlclNlY3JldEpXVEtleUZvckF1dGhTZXJ2aWNlMTIz', 'base64');
const header = b64url(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
const now = Math.floor(Date.now() / 1000);
const payload = b64url(JSON.stringify({ sub: 'admin@hospital.com', role: 'ROLE_ADMIN', type: 'access', iat: now, exp: now + 3600 }));
const data = `${header}.${payload}`;
const sig = crypto.createHmac('sha256', secret).update(data).digest('base64url');
const token = `${data}.${sig}`;

const headers = {
  'Content-Type': 'application/json',
  'Authorization': `Bearer ${token}`
};

async function testAdmissionsService() {
  console.log('--- TEST 1: GET /beds ---');
  let res = await fetch('http://localhost:8089/beds', { headers });
  let beds = await res.json();
  console.log(`Total beds returned: ${beds.length}`);
  console.log('Sample bed:', beds[0]);

  console.log('\n--- TEST 2: GET /beds/available ---');
  res = await fetch('http://localhost:8089/beds/available', { headers });
  let availableBeds = await res.json();
  console.log(`Available beds: ${availableBeds.length}`);

  console.log('\n--- TEST 3: POST /admissions (Admit Patient to Bed 1) ---');
  res = await fetch('http://localhost:8089/admissions', {
    method: 'POST',
    headers,
    body: JSON.stringify({
      patientId: 'patient-uuid-1234',
      admittingDoctorId: 'doctor-uuid-5678',
      bedId: 1,
      reasonForAdmission: 'Severe Pneumonia',
      notes: 'Admitted to General Ward bed B01'
    })
  });
  let admission = await res.json();
  console.log('Admission created:', admission);

  console.log('\n--- TEST 4: Verify Bed 1 status flipped to OCCUPIED ---');
  res = await fetch('http://localhost:8089/beds', { headers });
  beds = await res.json();
  const bed1 = beds.find(b => b.id === 1);
  console.log(`Bed 1 status after admission: ${bed1.status}`);

  console.log('\n--- TEST 5: Verify double-admit rejection on Bed 1 ---');
  res = await fetch('http://localhost:8089/admissions', {
    method: 'POST',
    headers,
    body: JSON.stringify({
      patientId: 'patient-uuid-9999',
      bedId: 1,
      reasonForAdmission: 'Duplicate Test'
    })
  });
  let errorObj = await res.json();
  console.log('Rejection response (HTTP', res.status, '):', errorObj);

  console.log(`\n--- TEST 6: PUT /admissions/${admission.id}/discharge ---`);
  res = await fetch(`http://localhost:8089/admissions/${admission.id}/discharge`, {
    method: 'PUT',
    headers,
    body: JSON.stringify({ notes: 'Patient recovered well' })
  });
  let discharged = await res.json();
  console.log('Discharged admission:', discharged);

  console.log('\n--- TEST 7: Verify Bed 1 status flipped back to AVAILABLE ---');
  res = await fetch('http://localhost:8089/beds', { headers });
  beds = await res.json();
  const bed1After = beds.find(b => b.id === 1);
  console.log(`Bed 1 status after discharge: ${bed1After.status}`);
}

testAdmissionsService().catch(console.error);
