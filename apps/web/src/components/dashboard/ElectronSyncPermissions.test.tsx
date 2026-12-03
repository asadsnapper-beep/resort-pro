import { afterEach, describe, expect, it, vi } from 'vitest';
import { act, cleanup, render, waitFor } from '@testing-library/react';

let currentRole = 'OWNER';
vi.mock('@/store/auth', () => ({
  useAuthStore: () => ({ token: 'test-token', user: { role: currentRole } }),
}));

import { OfflineBar } from './OfflineBar';
import { ElectronStatusBadge } from './ElectronStatusBadge';

afterEach(() => {
  cleanup();
  delete window.resortpro;
});

describe.each([
  ['OfflineBar', OfflineBar],
  ['ElectronStatusBadge', ElectronStatusBadge],
] as const)('%s sync role handling', (_name, Component) => {
  for (const role of ['OWNER', 'MANAGER', 'RECEPTIONIST', 'STAFF', 'SHAREHOLDER']) {
    it(`${role}: only Shareholder skips the initial and reconnect sync`, async () => {
      currentRole = role;
      let onOnline: ((online: boolean) => void) | undefined;
      let onRequest: (() => void) | undefined;
      const triggerSync = vi.fn().mockResolvedValue({ success: false });
      window.resortpro = {
        isElectron: true,
        isOnline: () => true,
        onOnlineChange: (callback: (online: boolean) => void) => { onOnline = callback; return () => {}; },
        onSyncTokenRequest: (callback: () => void) => { onRequest = callback; return () => {}; },
        onQueueStats: () => () => {},
        getQueueStats: vi.fn().mockResolvedValue({ pending: 0, failed: 0, total: 0 }),
        triggerSync,
      } as unknown as typeof window.resortpro;
      render(<Component />);
      if (role === 'SHAREHOLDER') {
        await act(async () => {});
        expect(triggerSync).not.toHaveBeenCalled();
        await act(async () => { onOnline?.(true); onRequest?.(); });
        expect(triggerSync).not.toHaveBeenCalled();
      } else {
        await waitFor(() => expect(triggerSync).toHaveBeenCalledWith('test-token'));
      }
    });
  }
});
