package algorithms

import (
	"encoding/binary"
	"encoding/hex"
	"io"
	"math"
	"math/bits"
)

// o ile bitów obracać w każdej rundzie
var md5Shifts = [4][4]int{
	{7, 12, 17, 22},
	{5, 9, 14, 20},
	{4, 11, 16, 23},
	{6, 10, 15, 21},
}

var md5Constants [64]uint32

// init uruchamia się sam, przed main
func init() {
	for i := range md5Constants {
		md5Constants[i] = uint32(math.Abs(math.Sin(float64(i+1))) * (1 << 32))
	}
}

func MD5(r io.Reader) (string, error) {
	state := [4]uint32{0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476}

	err := forEachBlock(r, binary.LittleEndian, func(block []byte) {
		// 64 bajty -> 16 liczb po 4 bajty
		var words [16]uint32
		for i := range words {
			words[i] = binary.LittleEndian.Uint32(block[4*i:])
		}

		a, b, c, d := state[0], state[1], state[2], state[3]

		for i := 0; i < 64; i++ {
			var f uint32 // wynik mieszania b, c, d
			var g int    // którą liczbę z porcji wziąć

			switch {
			case i < 16:
				f, g = (b&c)|(^b&d), i
			case i < 32:
				f, g = (d&b)|(^d&c), (5*i+1)%16
			case i < 48:
				f, g = b^c^d, (3*i+5)%16
			default:
				f, g = c^(b|^d), (7*i)%16
			}

			sum := a + f + words[g] + md5Constants[i]
			newB := b + bits.RotateLeft32(sum, md5Shifts[i/16][i%4])
			a, b, c, d = d, newB, b, c // przesunięcie
		}

		state[0] += a
		state[1] += b
		state[2] += c
		state[3] += d
	})
	if err != nil {
		return "", err
	}

	// 4 liczby -> 16 bajtów -> 32 znaki
	var digest [16]byte
	for i, word := range state {
		binary.LittleEndian.PutUint32(digest[4*i:], word)
	}
	return hex.EncodeToString(digest[:]), nil
}