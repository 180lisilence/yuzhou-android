import sys
WIN = 16
def make(bp, np, op):
    base = open(bp,'rb').read(); new = open(np,'rb').read()
    idx = {}
    for o in range(0, len(base)-WIN+1):
        k = base[o:o+WIN]
        if k not in idx: idx[k] = o
    out = bytearray(b'YZD1'); pending = bytearray()
    def flush():
        if pending:
            out.append(ord('A')); out.extend(len(pending).to_bytes(4,'big')); out.extend(pending); pending.clear()
    p = 0; n = len(new)
    while p < n:
        hit = None
        if p + WIN <= n:
            hit = idx.get(new[p:p+WIN])
        if hit is None:
            pending.append(new[p]); p += 1
        else:
            b = hit; q = p
            while q < n and b < len(base) and new[q] == base[b]:
                q += 1; b += 1
            flush(); out.append(ord('C')); out.extend(hit.to_bytes(4,'big')); out.extend((q-p).to_bytes(4,'big')); p = q
    flush(); open(op,'wb').write(out); print('patch', len(out), 'of', len(new))
make(sys.argv[1], sys.argv[2], sys.argv[3])
