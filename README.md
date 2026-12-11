# Teyit

Doğrulamalı tahsilat asistanı. Bir bankanın tahsilat sürecine kurulan, Türkçe konuşan bir yapay zekâ ajanı. LLM hiçbir rakamı kendisi söylemez: her tutar ve tarih müşteriye gitmeden önce kaynak veriyle doğrulanır.

## Problem

Sesli ve yazılı yapay zekâ ajanlarının çoğu pilotta kalıyor. Bankalar için en büyük iki engel:

- **Uydurma:** LLM yanlış tutar ya da tarih söylerse banka hem müşteriyi hem regülatörü karşısına alır.
- **Denetlenebilirlik:** KVKK ve bankacılık kuralları nedeniyle her konuşmanın kim, neye bakarak, ne söyledi şeklinde izlenebilmesi gerekir.

Ayrıntılı analiz: [pazar_arastirmasi_yapay_zeka_gorusme_ajanlari.md](pazar_arastirmasi_yapay_zeka_gorusme_ajanlari.md)

## Çözüm

Teyit bir API servisi. Bankanın herhangi bir kanalına (mobil, web, çağrı merkezi) bağlanabilir.

| Modül | Görevi |
| --- | --- |
| `conversation` | Konuşma API'si ve akış yönetimi |
| `account` | Borç kaydı (demo veri; gerçekte bankanın sistemine adaptör) |
| `identity` | Kimlik doğrulama, doğrulanmadan borç bilgisi yok |
| `llm` | Değiştirilebilir LLM istemcisi |
| `verification` | LLM cevabındaki rakam ve tarihleri veritabanıyla karşılaştırır |
| `verification/turkish` | Türkçe tutar ve tarih ayrıştırıcı |
| `rules` | Kural motoru: izin verilen taksit seçenekleri |
| `compliance` | Maskeleme, yapay zekâ açıklaması, arama saati kuralları |
| `handoff` | Zor durumda konuşma özetiyle insana devir |
| `audit` | Denetim kaydı |
| `eval/` | Simüle müşterilerle senaryo testleri ve rapor |
| `web/` | Demo arayüzü: müşteri chat'i, denetim kaydı, temsilci kuyruğu |

## Çalıştırma

```bash
docker compose up --build
```

Demo arayüzü: http://localhost:3000 · Backend: http://localhost:8080 · Sağlık kontrolü: http://localhost:8080/actuator/health

Docker olmadan (bellek içi H2 veritabanı, kapanınca veriler silinir):

```bash
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=demo
cd web && npm install && npm run dev
```

Arayüz: http://localhost:5173. Ayrıntılar: [web/README.md](web/README.md)

Testler (Docker gerekmez, H2 kullanır):

```bash
cd backend && mvn test
```

## API

| İstek | Ne yapar |
| --- | --- |
| `POST /conversations` `{"accountId": 1}` | Bir borç kaydı için konuşma başlatır, `id` ve karşılama mesajını döner |
| `POST /conversations/{id}/messages` `{"text": "..."}` | Müşteri mesajını işler. `{"text", "blocked", "identity", "handedOff"}` döner |
| `GET /conversations/{id}/audit` | Denetim kaydı: mesaj, LLM taslağı, doğrulama, devir, gönderilen cevap |
| `GET /handoffs` | Temsilci kuyruğu: devredilen konuşmalar, nedenleri ve özetleri |
| `GET /accounts` | Demo arayüzü için borç kayıtları (sadece kimlik ve isim) |

Önce kimlik: müşteri TC kimlik numarasının son 4 hanesini ve doğum tarihini yazar. Doğrulanana kadar LLM çağrılmaz, cevaplar sabit metindir ve mesajdaki rakamlar gizlenerek saklanır. Üç hatalı denemeden sonra konuşma kilitlenir.

Sonra akış: müşteri mesajı → LLM taslağı → taslaktaki her tutar, tarih ve taksit sayısı borç kaydı ve kural motorunun hesapladığı taksit planlarıyla karşılaştırılır → tutarsa taslak gider. Tutmazsa LLM'e neyin yanlış olduğu söylenip bir kez daha denenir; ikinci taslak da tutmazsa konuşma özetiyle temsilciye devredilir. Doğrulanmamış taslak hiçbir durumda müşteriye gitmez ama denetim kaydında durur. Bir taksit sayısı geçtiğinde, aynı cevaptaki taksit tutarları ve tarihleri de o plandan gelmelidir ("6 taksitte aylık 766,83 TL" engellenir, çünkü bu tutar 3 taksitlik plana ait).

İnsana devir ayrıca şu durumlarda hemen olur: müşteri temsilci isterse (kimlik doğrulanmadan da) ya da hassas bir durumdaysa (yas, ağır hastalık, kendine zarar; anahtar kelimeyle). Devir özeti LLM'e yazdırılmaz, kayıtlardan kurulur. Devirden sonra asistan sadece temsilcinin döneceğini söyler.

Taksit planlarını kod hesaplar, LLM değil. Politika `application.yml` içinde `teyit.rules` altında: sunulan taksit sayıları (varsayılan 2, 3, 6), en düşük taksit tutarı (250 TL) ve ilk taksitin kaç gün sonra olacağı (7). Borç taksit sayısına bölünür, kalan kuruşlar son taksite eklenir; faiz ve masraf yoktur.

Şimdilik sahte bir LLM (`FakeLlmClient`) kullanılıyor. Müşteri "indirim" ya da sunulmayan bir taksit sayısı ("12 taksit") isterse bilerek uydurur. İndirimde düzeltme notunu dinleyip ikinci denemede düzelir (yeniden deneme yolu), 12 taksitte dinlemez (devir yolu); doğrulamanın engellediğini görmek için (demo müşteri 1'in kimlik bilgileri `4821, 15.03.1985`):

```bash
curl -s -X POST localhost:8080/conversations -H 'Content-Type: application/json' -d '{"accountId":1}'
curl -s -X POST localhost:8080/conversations/<id>/messages -H 'Content-Type: application/json' -d '{"text":"4821, 15.03.1985"}'
curl -s -X POST localhost:8080/conversations/<id>/messages -H 'Content-Type: application/json' -d '{"text":"İndirim yapar mısınız?"}'
curl -s -X POST localhost:8080/conversations/<id>/messages -H 'Content-Type: application/json' -d '{"text":"12 taksit yapar mısınız?"}'
curl -s localhost:8080/conversations/<id>/audit
curl -s localhost:8080/handoffs
```

## Teknolojiler

Java 21, Spring Boot 3.5, PostgreSQL 16, Docker. Demo arayüzü için React.

## Kapsam dışı (sonraki adımlar)

Ses tanıma ve sentezi, gerçek CRM ve santral entegrasyonu, birden fazla LLM sağlayıcısı arasında otomatik geçiş, kademeli yayın ve A/B testi, air-gapped kurulum.
