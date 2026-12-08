import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { NativeBridgeError, unwrapNativeResponse } from '../src/services/native-android.ts';
const success = (data, requestId = 'ct-test-1') => ({ contractVersion: 1, requestId, ok: true, data });
describe('Android native bridge contract v1', () => {
  it('unwraps a valid success envelope', () => assert.deepEqual(unwrapNativeResponse(success({ platform: 'android' }), 'ct-test-1'), { platform: 'android' }));
  it('rejects unsupported contract versions', () => assert.throws(() => unwrapNativeResponse({ ...success({}), contractVersion: 2 }, 'ct-test-1'), /sözleşmesi/));
  it('rejects mismatched request IDs', () => assert.throws(() => unwrapNativeResponse(success({}, 'ct-other'), 'ct-test-1'), /kimliği eşleşmiyor/));
  it('preserves typed native error code and retryability', () => {
    const response = { contractVersion: 1, requestId: 'ct-test-1', ok: false, error: { code: 'SNAPSHOT_EXPORT_FAILED', message: 'Snapshot failed', retryable: true } };
    assert.throws(() => unwrapNativeResponse(response, 'ct-test-1'), (error) => error instanceof NativeBridgeError && error.code === 'SNAPSHOT_EXPORT_FAILED' && error.retryable === true);
  });
  it('rejects malformed envelopes and errors', () => {
    assert.throws(() => unwrapNativeResponse(null, 'ct-test-1'), /geçersiz/);
    assert.throws(() => unwrapNativeResponse({ contractVersion: 1, requestId: 'ct-test-1', ok: true }, 'ct-test-1'), /zarfı geçersiz/);
    assert.throws(() => unwrapNativeResponse({ contractVersion: 1, requestId: 'ct-test-1', ok: false, error: {} }, 'ct-test-1'), /hata nesnesi geçersiz/);
  });
});