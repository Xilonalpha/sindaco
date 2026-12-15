import assert from 'node:assert/strict';
import {validDate,validTurn,correlate,summarize} from '../mayor-web/operations.js';
for(const d of ['2026-01-01','2026-02-28','2026-12-31'])assert.equal(validDate(d),true);
for(const d of ['2026-02-29','2026-04-31','2025-01-01','2026-00-01','2026-01-01x'])assert.equal(validDate(d),false);
assert.equal(validTurn({}),false);assert.deepEqual(correlate({},[]),[]);assert.deepEqual(summarize([]),{total:0,water:0,confirmed:0,closed:0});console.log('11 assertions PASS');
