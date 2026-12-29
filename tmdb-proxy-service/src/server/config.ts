import { existsSync } from 'node:fs';

export function isAiStudioContainerEnv(
  env: Record<string, string | undefined> = process.env
): boolean {
  return Boolean(
    env.APP_URL ||
      env.SHARED_APP_URL ||
      env.K_SERVICE ||
      env.K_REVISION ||
      env.K_CONFIGURATION ||
      env.CLOUD_RUN_JOB ||
      env.GOOGLE_CLOUD_PROJECT ||
      (env === process.env && existsSync('/.aistudio'))
  );
}
