package algorithms

import (
	"encoding/binary"
	"io"
)

// czyta dane po 64 bajty i dla każdej porcji wywołuje process
func forEachBlock(r io.Reader, order binary.ByteOrder, process func(block []byte)) error {
	var buf [64]byte
	var total uint64

	for {
		n, err := io.ReadFull(r, buf[:])
		total += uint64(n)

		if err == nil { // pełna porcja
			process(buf[:])
			continue
		}
		if err != io.EOF && err != io.ErrUnexpectedEOF {
			return err // prawdziwy błąd
		}

		// koniec danych: dopełniamy ostatnią porcję (padding)
		buf[n] = 0x80
		clear(buf[n+1:])
		if n >= 56 { // długość się już nie zmieści
			process(buf[:])
			clear(buf[:])
		}
		order.PutUint64(buf[56:], total*8) // długość w bitach
		process(buf[:])
		return nil
	}
}