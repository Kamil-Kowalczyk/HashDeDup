package algorithms

import (
	"strings"
	"testing"
)

func TestMD5(t *testing.T) {
	got, err := MD5(strings.NewReader("abc"))
	if err != nil || got != "900150983cd24fb0d6963f7d28e17f72" {
		t.Errorf("zły wynik: %s, błąd: %v", got, err)
	}
}