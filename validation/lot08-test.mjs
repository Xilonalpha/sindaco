import assert from 'node:assert/strict';import {validateAnswer} from '../mayor-web/assistant-core.js';
const rows=[{id:'R:a'}];const test=(claims)=>validateAnswer(JSON.stringify({claims}),rows);
assert.equal(test([{text:'ok',refs:['R:a']}]),'ok [R:a]');assert.equal(test([{text:'bad',refs:['R:b']}]),null);assert.equal(test([{text:'bad',refs:[]}]),null);assert.equal(validateAnswer('bad',rows),null);assert.equal(test([]),'Evidenze insufficienti.');assert.equal(test([{text:'',refs:['R:a']}]),null);console.log('6/6 PASS');
