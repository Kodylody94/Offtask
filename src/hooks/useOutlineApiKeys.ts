import { useEffect, useState } from 'react';
import type { OutlineProvider } from '../utils/episodeUtils';

const storageKeys = {
  gemini: 'off-task-outline-key-gemini',
  openai: 'off-task-outline-key-openai',
} satisfies Record<OutlineProvider, string>;

function readKeys(): Record<OutlineProvider, string> {
  try {
    return {
      gemini: localStorage.getItem(storageKeys.gemini) ?? '',
      openai: localStorage.getItem(storageKeys.openai) ?? '',
    };
  } catch {
    return { gemini: '', openai: '' };
  }
}

export function useOutlineApiKeys() {
  const [keys, setKeys] = useState(readKeys);

  useEffect(() => {
    const onStorage = (event: StorageEvent) => {
      if (event.key === null || event.key === storageKeys.gemini || event.key === storageKeys.openai) {
        setKeys(readKeys());
      }
    };
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, []);

  function saveKey(provider: OutlineProvider, key: string) {
    if (key) {
      localStorage.setItem(storageKeys[provider], key);
    } else {
      localStorage.removeItem(storageKeys[provider]);
    }
    setKeys(current => ({ ...current, [provider]: key }));
  }

  return [keys, saveKey] as const;
}
