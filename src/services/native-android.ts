²×hº×.¶Ø^•«-ãM4¡ý|çÍÊ×¬ntent: string;
  fileName: string;
  mode: 'MERGE' | 'REPLACE_ALL';
  confirmed: boolean;
}): Promise<NativeBackupImportResult> {
  validateNativeBackupInput(input);
  if (input.confirmed !== true) throw new Error('Room verisini deÄŸiÅŸtirmek iÃ§in aÃ§Ä±k onay gerekli.');
  const requestId = createRequestId();
  const value = unwrapNativeResponse(
    await NativeBridge.importBackupDocument({ ...input, requestId }),
    requestId,
  );
  if (
    value.bridgeVersion !== NATIVE_BRIDGE_CONTRACT_VERSION ||
    value.mode !== input.mode ||
    !Number.isInteger(value.profileCount) ||
    !Number.isInteger(value.itemCount) ||
    !Number.isInteger(value.favoriteActorCount) ||
    !Number.isInteger(value.tombstoneCount) ||
    !Number.isInteger(value.cinemaKunyeCount) ||
    typeof value.activeProfileId !== 'string'
  ) {
    throw new Error('Android yedek aktarÄ±m yanÄ±tÄ± ÅŸema doÄŸrulamasÄ±ndan geÃ§emedi.');
  }
  return value;
}

async function withNativePersistenceTimeout<T>(promise: Promise<T>, timeoutMs = 12_000): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  try {
    return await Promise.race([
      promise,
      new Promise<T>((_, reject) => {
        timer = setTimeout(() => reject(new NativeBridgeError({ code: 'NATIVE_TIMEOUT', message: 'Android kalÄ±cÄ± veri isteÄŸi zaman aÅŸÄ±mÄ±na uÄŸradÄ±.', retryable: true })), timeoutMs);
      }),
    ]);
  } finally {
    if (timer !== undefined) clearTimeout(timer);
  }
}

export async function readNativeStage3Records(group: Stage3Group, scopeId: string): Promise<Stage3ReadResult> {
  if (!isNativeAndroid()) throw new Error('Native persistence is available only on Android.');
  const requestId = createRequestId();
  const value = unwrapNativeResponse(await withNativePersistenceTimeout(NativeBridge.readStage3Records({ requestId, group, scopeId })), requestId);
  if (value.schemaVersion !== 1 || value.group !== group || value.scopeId !== scopeId || typeof value.recordsJson !== 'string') throw new Error('Native persistence response schema is invalid.');
  return value;
}
export async function writeNativeStage3Records(group: Stage3Group, scopeId: string, records: readonly { key: string; payload: unknown }[], requestId = createRequestId()): Promise<Stage3WriteResult> {
  if (!isNativeAndroid()) throw new Error('Native persistence is available only on Android.');
  if (!requestId || requestId.length > 120 || records.length > 5000) throw new Error('Native persistence request is invalid.');
  const recordsJson = JSON.stringify(records.map(({ key, payload }) => ({ key, payloadJson: JSON.stringify(payload) })));
  const value = unwrapNativeResponse(await withNativePersistenceTimeout(NativeBridge.writeStage3Records({ requestId, group, scopeId, recordsJson })), requestId);
  if (value.schemaVersion !== 1 || value.group !== group || value.scopeId !== scopeId || !Number.isInteger(value.recordCount)) throw new Error('Native persistence response schema is invalid.');
  return value;
}
