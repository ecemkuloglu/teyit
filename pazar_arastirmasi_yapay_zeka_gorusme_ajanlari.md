# Pazar Araştırması: Kurumsal Yapay Zekâ Müşteri Görüşme Ajanları

7 Aralık 2026 · Ecem

Doküman: https://claude.ai/artifact/RKuKjnJYxgVPLEGco9AoqG

## Özet

Sesli yapay zekâ ajanları 2026'da 3–5 milyar dolarlık, yılda %25–40 büyüyen bir pazar. En büyük alıcı finans sektörü. Ama pilotların çoğu canlıya çıkamıyor ve kazanan ürün en zeki ajan değil, bir bankanın güvenip canlıya alabileceği ürün olacak.

- **Rekabet:** Global tarafta Sierra, Parloa ve PolyAI gibi çok iyi fonlanmış platformlar var. Tahsilatta Skit.ai, Salient ve Prodigal uzmanlaşmış durumda. Türkiye'de SESTEK ve CBOT bankalarda yerleşik. ING Türkiye ve Fibabanka tahsilatı zaten otomatikleştirmiş.
- **Türkiye'nin koşulu:** KVKK, bankacılık sırrı ve BDDK kuralları nedeniyle bankalar için on-prem ya da yurt içi kurulum fiilen zorunlu.
- **Boşluk:** Cevabı doğrulama, uyumun koda dökülmesi, Türkçe rakam ve tutar doğruluğu, test ve izleme.
- **Prototip için çıkarım:** Ses yerine doğrulama katmanına ve denetim kaydına odaklanan, Türkçe, Docker'la kurulan bir tahsilat asistanı (aşağıda).

## Pazar büyüklüğü ve büyüme

Sesli yapay zekâ ajanları pazarı 2026'da yaklaşık 3–5 milyar dolar ve yılda %25–40 büyüyor. Rakamlar firmadan firmaya çok değişiyor, çünkü herkes pazarı farklı tanımlıyor ([JustCall karşılaştırması](https://justcall.io/blog/ai-voice-agents-market-and-forecast.html)).

| Pazar | 2026 tahmini | Uzun vade | Büyüme (CAGR) | Kaynak |
| --- | --- | --- | --- | --- |
| Sesli yapay zekâ ajanları (sadece platform) | 3,5 milyar $ | 35,2 milyar $ (2033) | %39 | [Grand View Research](https://grandviewresearch.com/industry-analysis/ai-voice-agents-market-report) |
| Sesli yapay zekâ ajanları (geniş tanım) | 5,1 milyar $ | 43,8 milyar $ (2036) | %24 | [Meticulous Research](https://www.meticulousresearch.com/product/voice-ai-agents-market-6938) |
| Çağrı merkezinde yapay zekâ | 5,08 milyar $ | 13,15 milyar $ (2031) | %21 | [Mordor Intelligence](https://www.mordorintelligence.com/industry-reports/ai-market-in-call-center-applications) |
| Conversational AI (chatbot + ses + asistan) | 17 milyar $ (2025) | 49,8 milyar $ (2031) | %19,6 | [MarketsandMarkets](https://www.marketsandmarkets.com/Market-Reports/ai-recruiting-market-49043506.html) |
| Tahsilatta yapay zekâ platformları | 1,4 milyar $ | 5,8 milyar $ (2034) | %19,5 | [Stratistics MRC](https://www.giiresearch.com/report/smrc2059092-ai-based-debt-collection-recovery-platforms-market.html) |
| Tahsilat hizmetleri (tüm sektör) | 30,9 milyar $ | 37,7 milyar $ (2031) | %4 | [Mordor Intelligence](https://mordorintelligence.com/industry-reports/debt-collection-services-market) |

**Neden bu kadar hızlı büyüyor:**

- **Maliyet:** Çağrı merkezi maliyetinin büyük kısmı insan emeği. Gartner'a göre conversational AI 2026'da çağrı merkezlerinin işgücü maliyetini 80 milyar dolar azaltacak ([CX Today](https://cxtoday.com/why-voice-ai-adoption-is-accelerating-in-2026)).
- **En büyük müşteri finans sektörü:** 2025'te çağrı merkezi yapay zekâ gelirinin %27,4'ü bankacılık, finans ve sigortadan geldi ([Voxbooster, Mordor verisi](https://voxbooster.com/blog/voice-agent-contact-center-automation-statistics-2026)). Lupitor'un hedeflediği alan tam olarak bu.
- **Uyarı:** Gartner'a göre müşteri hizmetleri yöneticilerinin sadece %24'ü yapay zekâdan pozitif finansal getiri görmüş (aynı kaynak). Pazar büyük, ama canlıya alıp değer üretmek hâlâ zor. Forward-deployed mühendislik bu yüzden var.

## Oyuncular

Pazar dört gruba ayrılıyor. Genel kurumsal platformlar, tahsilata özel sesli yapay zekâ şirketleri, Türkiye'deki yerleşik oyuncular ve Türkiye'de işe alım yapan yeni girişimler. Bankaların bir kısmı da kendi çözümünü kuruyor.

| Oyuncu | Grup | Odak | Dikkat çeken bilgi |
| --- | --- | --- | --- |
| [Sierra](https://atlan.com/know/ai-agent/ai-agent-applications/best-conversational-ai-agent-platforms/) | Genel kurumsal | Chat + ses, sonuca göre fiyat | Mayıs 2026'da 15 milyar $ üzeri değerlemeyle 950 milyon $ topladı |
| [Parloa](https://www.parloa.com/knowledge-hub/sierra-ai-alternatives/) | Genel kurumsal | Çağrı merkezi, düzenlemeye tabi sektörler | 130'dan fazla dil, Avrupa ve GDPR odaklı |
| [PolyAI](https://www.parloa.com/knowledge-hub/best-conversational-ai-platforms/) | Genel kurumsal | Sadece ses, gelen çağrılar | Yüksek otomasyon oranı hedefliyor |
| Kore.ai, Salesforce Agentforce | Genel kurumsal | Geniş platform | [Gartner](https://atlan.com/know/ai-agent/ai-agent-applications/best-conversational-ai-agent-platforms/) Magic Quadrant lideri |
| [Skit.ai](https://www.startuphub.ai/startups/skit.md) | Tahsilat | Sesli tahsilat, ajanslar ve alacaklılar | ~54 milyon $ yatırım, New York, ~172 kişi |
| [Salient](https://www.webpronews.com/salients-ai-collections-surge-25m-arr-zero-churn-in-two-years) | Tahsilat | Araç kredisi tahsilatı | 25 milyon $ yıllık gelir, 500 milyon $ değerleme, iki yılda sıfır müşteri kaybı |
| [Prodigal](https://yourstory.com/2025/12/prodigal-ai-debt-collection-loan-servicing-platform-funding) | Tahsilat | Kredi servisi + tahsilat; ses, SMS, e-posta | Tüketici finansına özel |
| [interface.ai](https://www.cbinsights.com/company/interfaceai) | Tahsilat | Küçük bankalar ve kredi birlikleri | Kimlik doğrulama, ödeme sözü alma, ödeme linki, insana devir |
| [SESTEK](https://paradergi.com.tr/teknoloji/2026/03/06/ses-analizinde-dunya-devi-bir-turk) | Türkiye, yerleşik | Kendi ses tanıma ve sentez motoru, ajanlar, analitik | 20'den fazla ülke, 550'den fazla kurumsal müşteri; [Unifonic](https://www.sestek.com/blog/ai-avatars-in-banking-the-ajman-bank-story) tarafından satın alındı |
| [CBOT](https://www.cbot.ai/tahsildar/debt-collection-compliance/) | Türkiye, yerleşik | Chat + ses, tahsilat ürünü (Tahsildar) | [Türkiye Finans](https://www.cbot.ai/wp-content/uploads/2025/04/TR-Turkiye-Finans-Musteri-Hikayesi.pdf) müşterisi |
| [Lupitor](https://www.lupitor.com/) | Türkiye'de aktif girişim | Doğrulamalı ses + chat ajanları, on-prem | Pronet'te 12 süreç; 2025'te kuruldu |
| [Freya](https://www.ycombinator.com/companies/freya) | Türkiye'de aktif girişim | Bankalar, sigorta, finans için ses ajanları | YC S25, [3,5 milyon $ seed](https://tracxn.com/d/companies/freya/__Rx_StIoTeSLttT1iOCGZKGiNMiWv2-XetrVUqhuJefI), İstanbul'da işe alım |
| [Sesvia](https://webrazzi.com/2026/04/17/isletmeler-icin-yapay-zeka-destekli-cagri-merkezi-otomasyonu-sunan-platform-sesvia/) | Türkiye, KOBİ | KOBİ'ler için çağrı asistanı | Henüz yatırım almamış |
| [Akbank](https://www.capital.com.tr/finans/bankacilik/akbanktan-odeme-cozumlerinde-uretken-yapay-zeka-donemi) | Banka içi | Kredili ürünlerde ödeme çözümü | Haziran 2026'da agentic sesli asistanı devreye aldı |

**Türkiye'de tahsilat otomasyonu zaten çalışıyor.** SESTEK'e göre [ING Türkiye](https://www.sestek.com/success-stories/ing-bank-2) tahsilat aramalarının yarısından fazlasını konuşmalı IVR'a taşıdı. Bankanın verilerine göre temsilci yükü %50 azaldı ve dijital kanaldaki ödeme sözleşmeleri %58 arttı. [Fibabanka](https://www.sestek.com/success-stories/fibabanka) da tahsilat operasyonunu SESTEK ajanlarıyla otomatikleştirdi. Yani yeni bir oyuncunun "sesli tahsilat yapıyoruz" demesi yetmiyor. Doğruluk, denetlenebilirlik ve kurulum esnekliğiyle ayrışması gerekiyor.

## Türkiye pazarı ve regülasyon

Türkiye'de bir bankaya satış yapmanın önündeki asıl engel teknoloji değil, verinin nerede durduğu ve görüşmenin kurallara uyup uymadığı. Ürünün mimarisi bu kurallara göre tasarlanmalı.

| Kural | Ne diyor | Ürüne etkisi |
| --- | --- | --- |
| KVKK md. 9, yurt dışına veri aktarımı | 2024 değişikliğiyle daha esnek bir rejime geçildi, en yaygın güvence standart sözleşmeler ([Gün + Partners](https://gun.av.tr/media/uirdjt3w/fikir-liderligi-kvkk-2026.pdf)) | Ses kaydı ve transkript yurt dışındaki bir LLM'e gidiyorsa sözleşme ve bildirim gerekir |
| Bankacılık sırrı ve BDDK bulut kuralları | Kritik verinin yurt içinde depolanması isteniyor ([lokalizasyon özeti](https://mbkaya.com/hukuk/turkiye-kisisel-veri-lokalizasyon.pdf)) | Bankalar için on-prem ya da yurt içi bulut fiilen zorunlu |
| Banka görüşme kayıtları | Kayıtlar müşteri sırrı içerebilir. KVKK bir kararında bu verilerin maskelenerek verilmesini istedi ([KVKK karar](https://www.kvkk.gov.tr/Icerik/8881/2024-592)) | Transkriptte otomatik maskeleme ve kontrollü erişim gerekir |
| Tahsilat arama kuralları (varlık yönetim şirketleri) | Pazar ve resmi tatiller hariç 09:00–20:00 arası arama. Ulaşılamazsa günde en fazla 3 arama. Görüşme olduysa sonraki arama için en az 5 iş günü ([FFK Hukuk](https://www.ffkpartnerhukuk.com.tr/icra-borcu-olanlar-dikkat-borcluyu-sik-sik-aramak-suc-mu/)) | Arama planlayıcısında saat ve sıklık limitleri kodla zorlanmalı |
| Borçlunun yakınlarını aramak | KVKK'ya göre hukuki dayanak yoksa borç bilgisini yakınlarla paylaşmak ihlal olabilir (aynı kaynak) | Ajan, kimlik doğrulamadan borç bilgisi vermemeli |
| AB Yapay Zekâ Yasası md. 50 | 2 Ağustos 2026'dan beri kişiye yapay zekâyla konuştuğu söylenmeli ([Cooley](https://www.cooley.com/news/insight/2026/2026-08-03-eu-ai-act-transparency-obligations-take-effect-2-august-2026)). Uyulmazsa 15 milyon € ya da cironun %3'üne kadar ceza ([CMS](https://cms.law/en/deu/legal-updates/eu-ai-act-transparency-real-world-examples)) | Türkiye'de doğrudan bağlayıcı değil, ama AB'ye satış yapacak her ürün için şart. Konuşma başında açıklama yapılmalı |

**Piyasanın gidişatı:** BDDK ve KKB'nin Şubat 2026'daki çalıştayına yaklaşık 30 bankadan 100'e yakın BT yöneticisi katıldı ([Capital](https://www.capital.com.tr/haberler/tum-haberler/finans-sektoru-icin-kritik-esik-yapay-zeka-ve-bulutta-yeni-donem)). Gündemde orta ve küçük bankalar için ortak yapay zekâ altyapısı vardı. Bu da kendi altyapısını kuramayan bankaların yönetilen ama yurt içinde kalan çözümlere yöneleceğini gösteriyor.

Açık soru: Tahsilat arama kurallarının bankalara da birebir uygulanıp uygulanmadığını hukukçuyla doğrulamak gerekiyor. Kaynak, kuralların her alacaklıya otomatik uygulanmadığını söylüyor.

## Pazardaki eksikler

Pazardaki en büyük boşluk demo ile canlı kullanım arasındaki fark. Pilotların %88'i canlıya çıkamıyor ([Haptik](https://www.haptik.ai/blog/why-ai-agents-dont-reach-production-and-how-voice-ai-breaks-the-pattern)). Müşteri hizmetleri yöneticilerinin sadece %24'ü yapay zekâdan pozitif getiri gördüğünü söylüyor ([Gartner, Voxbooster üzerinden](https://voxbooster.com/blog/voice-agent-contact-center-automation-statistics-2026)). Sorun genelde modelde değil, entegrasyonda, testte ve operasyonda.

| Eksik | Neden can yakıyor | Kaynak |
| --- | --- | --- |
| Demoda çalışıp canlıda çökmek | Demolar aynı anda çok çağrıyı, arka plan gürültüsünü, düşük kaliteli telefon sesini ve söz kesen kullanıcıları test etmiyor | [Picovoice](https://picovoice.ai/guide/voice-agents/common-failure-modes/) |
| Gecikme ve uydurma arasında sıkışmak | Gecikmeyi azaltmak için küçük modele geçilince uydurma oranı artıyor | [Parloa](https://www.parloa.com/knowledge-hub/conversational-ai-challenges/) |
| Tek bir ses tanıma sağlayıcısına bağımlılık | Ses tanıma servisi çökünce tüm sistem duruyor. Birden fazla sağlayıcı ve otomatik geçiş gerekiyor | [AssemblyAI](https://www.assemblyai.com/blog/nov-voice-ai-meetup-recap) |
| Zayıf entegrasyon ve insana devir | Ajan altı-yedi kurumsal sisteme dokunmak zorunda. Devir sırasında bağlam kayboluyor | [Murf](https://murf.ai/blog/why-ai-voice-agents-fail-in-production), [Appinventiv](https://appinventiv.com/blog/why-ai-voice-agents-fail/) |
| Konuşmanın değişkenliği | Ajanlar konuşma tanımadığı için değil, insan konuşmasının öngörülemezliği yüzünden başarısız oluyor | [McKinsey](https://www.mckinsey.com/capabilities/operations/our-insights/operations-blog/when-ai-voice-agents-struggle-and-how-to-raise-them-better) |
| Zayıf kimlik doğrulama | Sadece ses biyometrisi 2026'da yeterli bir doğrulama yöntemi değil (ses klonlama riski) | [SoftwareSeni](https://www.softwareseni.com/when-voice-agents-go-wrong-production-failure-modes-and-how-to-prevent-them/) |
| Test ve izleme eksikliği | Ekipler ajanları elle test ediyor ve hataları kaçırıyor. Bu alanda sadece test için yeni girişimler çıkıyor | [YC dizini](https://www.ycombinator.com/companies/industry/conversational-ai) |

**Türkiye'ye özel boşluklar (benim değerlendirmem, kaynaklı değil):**

- **Türkçe ses tanıma:** Global platformların çoğu İngilizce'de güçlü. Türkçenin ekli yapısı, telefon hattındaki düşük ses kalitesi ve rakamların okunuşu (TL tutarları, tarihler, TC kimlik numarası) en çok hata çıkan yerler. SESTEK'in kendi motoruyla öne çıkmasının bir nedeni bu.
- **Yerleşik oyuncuların LLM geçişi:** Yerleşik oyuncular eski senaryo tabanlı konuşmalı IVR'dan LLM'li ajanlara geçiyor. Bu geçişte "cevabı doğrulama" henüz standart bir özellik değil.
- **Uyumun koda dökülmesi:** Arama saatleri, sıklık sınırları ve KVKK maskelemesi genelde süreçle yönetiliyor. Ürüne gömülü ve denetlenebilir değil.

## En iyi ürün için olmazsa olmazlar

En iyi ürün en zeki ajanı olan değil, bir bankanın güvenip canlıya alabileceği ürün. Liste yukarıdaki eksiklerden ve regülasyondan türetildi. Lupitor, Salient ve interface.ai'nin öne çıkardığı özelliklerle de örtüşüyor.

**1. Doğruluk ve güven**

- **Cevabı söylemeden önce doğrulama:** Tutar, tarih, faiz gibi her rakam gerçek kaynaktan (core bankacılık, CRM) okunmalı ve kontrol edilmeli. LLM rakam üretmemeli.
- **Kurala bağlı teklifler:** Taksit ve indirim teklifleri LLM'in serbest kararları değil, bankanın kural motorunun çıktısı olmalı. Pazarlık sınırları kodda tanımlı olmalı.
- **Kimlik doğrulama olmadan bilgi yok:** Doğrulama sadece ses biyometrisiyle değil, en az iki faktörle yapılmalı (örneğin bilgi sorusu + SMS kodu). Doğrulanmayan kişiye borç bilgisi verilmemeli.

**2. Uyum, ilk günden ürüne gömülü**

- Konuşma başında yapay zekâ olduğu açıklanmalı.
- Arama saati ve sıklık limitleri kodla zorlanmalı (09:00–20:00, günde en fazla 3 deneme gibi).
- Transkriptte TC kimlik numarası, kart ve hesap numarası otomatik maskelenmeli.
- Her konuşmada kelime düzeyinde transkript, ajanın hangi veriye bakarak ne söylediği ve hangi kuralın tetiklendiği kaydedilmeli. Denetçi bunu sonradan izleyebilmeli.

**3. Kurulum esnekliği**

- Aynı ürün yönetilen bulutta, yurt içi bulutta ve internete kapalı (air-gapped) kurulumda çalışabilmeli.
- Modeller (ses tanıma, LLM, ses sentezi) değiştirilebilir olmalı. Bir sağlayıcı çökerse otomatik olarak diğerine geçilmeli.
- Container tabanlı kurulum ve tek komutla ayağa kalkan bir ortam olmalı (Docker, Kubernetes).

**4. Konuşma kalitesi**

- Ortalama cevap gecikmesi düşük olmalı. Kesin bir eşik kaynağı bulamadım. Kaynaklarda 800 ms civarı "fark edilir" sınır olarak geçiyor ([Velocity](https://www.velsof.com/?p=2847)).
- Kullanıcı söz kestiğinde ajan hemen susmalı (barge-in).
- Türkçe rakam, tarih ve tutarlar doğru okunmalı ve anlaşılmalı.

**5. Entegrasyon ve insana devir**

- CRM, core bankacılık, santral ve ödeme sistemleri için hazır bağlayıcılar olmalı.
- İnsana devirde özet, doğrulanmış kimlik ve müşterinin niyeti temsilcinin ekranına gitmeli. Müşteri her şeyi baştan anlatmamalı.
- Zor durumlar (mali sıkıntı, itiraz, şikayet, öfke) tanınıp insana yönlendirilmeli.

**6. Test, ölçüm ve iyileştirme**

- Canlıya çıkmadan önce otomatik test: simüle edilmiş müşterilerle yüzlerce senaryo, gürültülü ses, söz kesme.
- Kademeli yayın: trafiğin bir kısmıyla başlama, A/B testi, sorun çıkarsa geri alma.
- İş sonucunu gösteren paneller: ödeme sözü oranı, tahsil edilen tutar, insana devir oranı, uydurma oranı. Sadece "çağrı sayısı" değil.

**7. İş modeli**

- Sonuca göre fiyatlama (çözülen konuşma ya da tahsil edilen tutar üzerinden) giderek yaygınlaşıyor. [Sierra](https://www.helpshift.com/?p=46095) sadece başarılı çözümler için ücret alıyor.
- Forward-deployed mühendislik bir maliyet değil, ürünün parçası. Kurulumu müşteriyle birlikte yapan ekip, canlıya çıkamayan %88'lik pilotların karşısındaki çözüm.

## Prototip için kapsam önerisi

Prototip, olmazsa olmazların ilk ikisini (doğruluk ve uyum) küçük ölçekte göstermeli. Ses, ölçek ve gerçek entegrasyonlar kapsam dışı kalmalı. Hedef süre 2–3 gün.

| Kapsamda | Kapsam dışı (README'de "sonraki adım" olarak) |
| --- | --- |
| Türkçe chat arayüzü (React) | Ses tanıma ve ses sentezi |
| Sahte core bankacılık verisi (H2 ya da PostgreSQL) | Gerçek CRM ve santral entegrasyonu |
| Kimlik doğrulama adımı (doğrulanmadan borç bilgisi yok) | Ses biyometrisi |
| Doğrulama katmanı: LLM cevabındaki rakamlar veritabanıyla karşılaştırılıyor, tutmazsa cevap engelleniyor | Birden fazla model sağlayıcısı arasında otomatik geçiş |
| Kural motoru: taksit teklifleri sınırlar içinde, LLM serbest teklif yapamıyor | Kademeli yayın ve A/B testi |
| Denetim kaydı: her mesaj, bakılan veri, tetiklenen kural | Gerçek zamanlı panel |
| Transkriptte TC kimlik ve kart numarası maskeleme | Air-gapped kurulum |
| Konuşma başında yapay zekâ açıklaması, zor durumda insana devir | Arama planlayıcısı |
| `docker-compose` ile tek komutla kurulum | Kubernetes |

**Teknik yığın:** Java Spring Boot backend, React chat ekranı, PostgreSQL, Docker. LLM için bir API ya da yerelde çalışan küçük bir model. Yerel model seçilirse "veri dışarı çıkmıyor" iddiası da gösterilmiş olur.

**Demo senaryosu (2–3 dakika):**

1. Müşteri borcunu soruyor. Ajan önce kimlik doğrulaması istiyor.
2. Doğrulama sonrası ajan doğru tutarı ve son ödeme tarihini söylüyor.
3. Müşteri taksit istiyor. Ajan kural motorunun izin verdiği seçenekleri sunuyor ve ödeme sözü alıyor.
4. LLM'in yanlış tutar ürettiği bir durum zorlanıyor. Doğrulama katmanı cevabı engelliyor.
5. Müşteri "işimi kaybettim" diyor. Ajan konuşmayı özetle insana devrediyor.
6. Denetim ekranında tüm adımlar ve maskelenmiş transkript gösteriliyor.

Bu senaryonun 4. adımı prototipin en güçlü anı. Pazardaki en büyük korkuyu (uydurma) ve çözümünü tek bir ekranda gösteriyor.

## Kaynaklar

Her rakamın kaynağı ilgili satırın yanında link olarak duruyor. Pazar büyüklüğü rakamları araştırma şirketlerinin tahminleri ve birbirleriyle çelişiyor. Şirket rakamları (ING Türkiye, Salient, Pronet) şirketlerin kendi açıklamaları. Tam olarak açılıp okunan ana sayfalar:

- [Lupitor ana sayfa](https://www.lupitor.com/)
- [SESTEK, ING Türkiye vaka çalışması](https://www.sestek.com/success-stories/ing-bank-2)
- [FFK Hukuk, tahsilat araması kuralları](https://www.ffkpartnerhukuk.com.tr/icra-borcu-olanlar-dikkat-borcluyu-sik-sik-aramak-suc-mu/)

Diğer kaynaklar arama sonuçlarındaki sayfa özetlerinden alındı. Bir karar bu rakamlara dayanacaksa önce ilgili sayfayı açıp kontrol etmek gerekir.
