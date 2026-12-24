// SPDX-FileCopyrightText: 2026 anddea

// Exercise the actual generated shim in isolated JavaScript contexts, no WebView/network required.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const script = fs.readFileSync(process.argv[2], 'utf8');
function context(origin, main = true) {
  const messages = [], callbacks = [];
  const window = {__rvxGoogleSignIn: {postMessage: value => messages.push(value)},
    setDgResult: value => callbacks.push(value), setFido2SkResult: value => callbacks.push(value)};
  window.top = main ? window : {};
  vm.runInNewContext(script, {window, location: {origin}, setTimeout: fn => fn()});
  return {window, messages, callbacks};
}
for (const origin of ['https://evil.invalid', 'http://accounts.google.com', 'https://accounts.google.com.evil.invalid']) {
  assert.equal(context(origin).window.mm, undefined);
}
assert.equal(context('https://accounts.google.com', false).window.mm, undefined);
const {window, messages, callbacks} = context('https://accounts.google.com');
assert.equal(window.mm.getAndroidId(), 'synthetic-id');
assert.equal(window.mm.getAccounts(), '["quote\\\"@example.invalid"]');
assert.equal(window.mm.getPlayServicesVersionCode(), 123);
assert.equal(window.mm.getPhoneNumber(), null);
window.mm.attemptLogin('sensitive-name', 'sensitive-password');
window.mm.log('sensitive-log');
window.mm.getDroidGuardResult('sensitive-challenge');
window.mm.startFido2SignRequest('sensitive-request');
assert.deepEqual(messages, []);
assert.equal(callbacks[0], '');
assert.equal(callbacks[1].errorCode, 9);
for (const name of ['showView', 'closeView', 'skipLogin', 'showKeyboard', 'hideKeyboard']) window.mm[name]();
assert.deepEqual(messages, ['showView', 'closeView', 'skipLogin', 'showKeyboard', 'hideKeyboard']);
window.mm.notifyOnTermsOfServiceAccepted('sensitive-input');
assert.equal(messages.at(-1), 'notifyOnTermsOfServiceAccepted');
assert.equal(Object.isFrozen(window.mm), true);
console.log('PASS: trusted main frame only; synchronous API preserved; credentials never forwarded');
