const http = require('http');

function get(url) {
  return new Promise((resolve, reject) => {
    const parsed = new URL(url);
    const req = http.request({
      hostname: parsed.hostname,
      port: parsed.port || 80,
      path: parsed.pathname + parsed.search,
      method: 'GET'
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

async function testAI() {
  const host = 'http://a0dc9961a66e6413a9d486f227d6d961-1669577640.us-east-1.elb.amazonaws.com';
  const query = encodeURIComponent('Chest pain and shortness of breath');
  
  const triageRes = await get(`${host}/api/v1/appointments/ai/triage?symptoms=${query}`);
  console.log('AI Triage Raw Response:', JSON.stringify(triageRes.body, null, 2));
}

testAI().catch(console.error);
