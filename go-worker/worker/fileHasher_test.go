package worker

import (
	"os"
	"path/filepath"
	"testing"
)

func TestHashFile(t *testing.T) {
	dir := t.TempDir() // katalog tymczasowy, sam się usunie
	err := os.WriteFile(filepath.Join(dir, "a.txt"), []byte("abc"), 0644)
	if err != nil {
		t.Fatal(err)
	}

	out, err := HashFile(dir, "a.txt", "MD5")
	if err != nil {
		t.Fatal(err)
	}
	if out.Hash != "900150983cd24fb0d6963f7d28e17f72" || out.SizeBytes != 3 {
		t.Errorf("zły wynik: %+v", out)
	}
}