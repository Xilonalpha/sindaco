import assert from 'node:assert/strict';
import {nextStatuses,safePoint,verifyPhoto} from '../mayor-web/workflow.js';
import {validateAnswer} from '../mayor-web/assistant-core.js';
assert.deepEqual(nextStatuses('SEGNALATO'),['IN_VERIFICA']);assert.deepEqual(nextStatuses('IN_VERIFICA'),['CONFERMATO','SEGNALAZIONE_SMENTITA']);assert.deepEqual(nextStatuses('CONFERMATO'),['RISOLTO']);assert.deepEqual(nextStatuses('RISOLTO'),[]);assert.deepEqual(nextStatuses('unknown'),[]);
const r={latitude:37,longitude:13,gpsConsentGranted:true,locationPrecision:'PUNTO'};assert(safePoint(r));assert(!safePoint({...r,gpsConsentGranted:false}));assert(!safePoint({...r,latitude:91}));assert(!safePoint({...r,locationPrecision:'STRADA'}));
const b=new Blob(['test'],{type:'image/jpeg'});assert(await verifyPhoto(b,'9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08'));assert(!await verifyPhoto(b,'0'.repeat(64)));assert(!await verifyPhoto(new Blob(['test']), '0'.repeat(64)));assert.equal(validateAnswer('null',[]),null);console.log('13/13 PASS');
