from __future__ import annotations

import threading
import time
from collections import deque


class SlidingWindowRateLimiter:
    """In-memory sliding-window rate limiter per client IP or user ID."""

    def __init__(self, max_requests: int = 60, window_seconds: int = 60) -> None:
        self._max_requests = max(1, max_requests)
        self._window_seconds = max(1, window_seconds)
        self._buckets: dict[str, deque[float]] = {}
        self._lock = threading.Lock()

    def allow(self, key: str, now: float | None = None) -> bool:
        ts = now if now is not None else time.monotonic()
        cutoff = ts - self._window_seconds
        with self._lock:
            q = self._buckets.setdefault(key, deque())
            while q and q[0] <= cutoff:
                q.popleft()
            if len(q) >= self._max_requests:
                return False
            q.append(ts)
            return True
