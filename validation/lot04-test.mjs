import assert from 'node:assert/strict';
import {located,csv,visualPrompt} from '../mayor-web/intelligence.js';
const r={gpsConsentGranted:true,latitude:37,longitude:13,locationPrecision:'PUNTO'};
assert.equal(located([r]).length,1);assert.equal(located([{...r,gpsConsentGranted:false}]).length,0);assert.equal(located([{...r,latitude:null}]).length,0);assert.equal(located([{...r,longitude:181}]).length,0);assert.equal(located([{...r,locationPrecision:'STRADA'}]).length,0);assert.ok(csv([{address:'=1+1'}]).includes("'=1+1"));assert.ok(csv([{address:'a"b'}]).includes('a""b'));assert.ok(visualPrompt().includes('non confermato'));console.log('8 assertions PASS');
