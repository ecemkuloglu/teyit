# web

Demo arayüzü (React + Vite + TypeScript). Solda müşterinin gördüğü chat, sağda bankanın gördüğü
denetim kaydı ve temsilci kuyruğu.

- **Müşteri ekranı:** borç kaydı seçilir, konuşma başlatılır. Hazır senaryo düğmeleri her yolu tek
  tıkla gösterir: kimlik, doğrulanmış cevap, taksit planı, indirim (engel → düzeltme),
  12 taksit (iki engel → devir), temsilci isteği, hassas durum.
- **Denetim kaydı:** her LLM taslağında kontrol edilen rakamlar yeşil/kırmızı işaretlenir; her
  rakamın hangi kaynak veriyle eşleştiği, LLM'e verilen düzeltme notu ve bakılan bütün kaynak veri görünür.
- **Temsilci kuyruğu:** devredilen konuşmalar, nedenleri ve kayıtlardan kurulan özetleri.

## Çalıştırma

Backend 8080'de çalışırken (Docker'sız: `cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=demo`):

```bash
npm install
npm run dev
```

http://localhost:5173 — `/api` istekleri Vite tarafından backend'e yönlendirilir. 5173 doluysa `PORT=5180 npm run dev`.
