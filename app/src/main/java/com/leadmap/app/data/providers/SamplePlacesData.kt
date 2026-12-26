package com.leadmap.app.data.providers

import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.OpenStatus
import com.leadmap.app.domain.model.ProviderType

/**
 * Curated Bangkok & Thailand field-sales dataset used when offline,
 * when no API key is configured, or when testing provider switching.
 */
object SamplePlacesData {
    private data class SeedPlace(
        val key: String,
        val name: String,
        val category: String,
        val address: String,
        val lat: Double,
        val lng: Double,
        val phone: String?,
        val website: String?,
        val rating: Double,
        val reviewCount: Int,
        val openStatus: OpenStatus
    )

    private val seeds = listOf(
        SeedPlace(
            key = "siam_roastery",
            name = "สยาม โรสเตอรี่ คาเฟ่",
            category = "คาเฟ่",
            address = "428/1 สยามสแควร์ ซอย 7 แขวงปทุมวัน เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7453, lng = 100.5338,
            phone = "02-251-8840",
            website = "https://siamroastery.example.th",
            rating = 4.7, reviewCount = 412, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "chula_brew",
            name = "สามย่าน คราฟต์ คอฟฟี่",
            category = "คาเฟ่",
            address = "944 ถ.พระรามที่ 4 แขวงวังใหม่ เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7336, lng = 100.5284,
            phone = "02-119-4022",
            website = "https://samyanbrew.example.th",
            rating = 4.5, reviewCount = 198, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "ari_drip",
            name = "อารีย์ มอร์นิ่ง ดริป",
            category = "คาเฟ่",
            address = "24 ซ.พหลโยธิน 7 แขวงพญาไท เขตพญาไท กรุงเทพฯ 10400",
            lat = 13.7796, lng = 100.5441,
            phone = "089-412-5508",
            website = "https://aridrip.example.th",
            rating = 4.8, reviewCount = 526, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "baan_thai_kitchen",
            name = "บ้านไทย ซิกเนเจอร์ คิทเช่น",
            category = "ร้านอาหาร",
            address = "18 ซ.สุขุมวิท 19 แขวงคลองเตยเหนือ เขตวัฒนา กรุงเทพฯ 10110",
            lat = 13.7392, lng = 100.5594,
            phone = "02-651-2244",
            website = "https://baanthai.example.th",
            rating = 4.6, reviewCount = 684, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "silom_bistro",
            name = "สีลม ไพรม์ บิสโทร",
            category = "ร้านอาหาร",
            address = "191 ถ.สีลม แขวงสีลม เขตบางรัก กรุงเทพฯ 10500",
            lat = 13.7283, lng = 100.5349,
            phone = "02-235-9910",
            website = "https://silombistro.example.th",
            rating = 4.4, reviewCount = 319, openStatus = OpenStatus.CLOSED
        ),
        SeedPlace(
            key = "ratchada_grill",
            name = "รัชดา สโมค แอนด์ กริลล์",
            category = "ร้านอาหาร",
            address = "125 ถ.รัชดาภิเษก แขวงดินแดง เขตดินแดง กรุงเทพฯ 10400",
            lat = 13.7654, lng = 100.5738,
            phone = "02-642-7721",
            website = "https://ratchadagrill.example.th",
            rating = 4.3, reviewCount = 240, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "lumina_dental",
            name = "ลูมิน่า เดนทัล คลินิก สาขาสยาม",
            category = "คลินิก",
            address = "991 อาคารสยามทาวเวอร์ ชั้น 5 ถ.พระรามที่ 1 เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7469, lng = 100.5322,
            phone = "02-658-3311",
            website = "https://luminadental.example.th",
            rating = 4.9, reviewCount = 287, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "sathorn_skin",
            name = "สาทร เมดิคอล สกิน คลินิก",
            category = "คลินิก",
            address = "98 ถ.สาทรเหนือ แขวงสีลม เขตบางรัก กรุงเทพฯ 10500",
            lat = 13.7228, lng = 100.5316,
            phone = "02-012-4490",
            website = "https://sathornskin.example.th",
            rating = 4.6, reviewCount = 164, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "thonglor_wellness",
            name = "ทองหล่อ เวลเนส แอนด์ รีแฮบ",
            category = "คลินิก",
            address = "283 ซ.สุขุมวิท 55 (ทองหล่อ) แขวงคลองตันเหนือ เขตวัฒนา กรุงเทพฯ 10110",
            lat = 13.7351, lng = 100.5819,
            phone = "02-712-6600",
            website = "https://thonglorwellness.example.th",
            rating = 4.7, reviewCount = 215, openStatus = OpenStatus.CLOSED
        ),
        SeedPlace(
            key = "asoke_fit",
            name = "อโศก แอคทีฟ คลับ ฟิตเนส",
            category = "ฟิตเนส",
            address = "211 ถ.อโศกมนตรี แขวงคลองเตยเหนือ เขตวัฒนา กรุงเทพฯ 10110",
            lat = 13.7418, lng = 100.5612,
            phone = "02-664-1209",
            website = "https://asokefit.example.th",
            rating = 4.5, reviewCount = 342, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "phayathai_pilates",
            name = "พญาไท สตูดิโอ พิลาทิส",
            category = "ฟิตเนส",
            address = "44 ถ.พญาไท แขวงถนนพญาไท เขตราชเทวี กรุงเทพฯ 10400",
            lat = 13.7568, lng = 100.5336,
            phone = "081-775-2390",
            website = "https://phayathaipilates.example.th",
            rating = 4.8, reviewCount = 128, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "chidlom_boutique",
            name = "ชิดลม บูทีค โฮเทล",
            category = "โรงแรม",
            address = "68 ซ.หลังสวน แขวงลุมพินี เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7429, lng = 100.5432,
            phone = "02-255-7800",
            website = "https://chidlomboutique.example.th",
            rating = 4.6, reviewCount = 891, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "sathorn_grand",
            name = "สาทร แกรนด์ เรสซิเดนซ์",
            category = "โรงแรม",
            address = "36 ถ.นราธิวาสราชนครินทร์ แขวงยานนาวา เขตสาทร กรุงเทพฯ 10120",
            lat = 13.7192, lng = 100.5305,
            phone = "02-210-9500",
            website = "https://sathorngrand.example.th",
            rating = 4.4, reviewCount = 540, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "siam_cowork",
            name = "แพลตฟอร์ม โคเวิร์กกิ้ง สเปซ",
            category = "ออฟฟิศ",
            address = "388 ถ.พระรามที่ 1 แขวงปทุมวัน เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7461, lng = 100.5364,
            phone = "02-090-1188",
            website = "https://platformcowork.example.th",
            rating = 4.7, reviewCount = 276, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "ploenchit_digital",
            name = "เพลินจิต ดิจิทัล เอเจนซี่",
            category = "ออฟฟิศ",
            address = "540 อาคารเมอร์คิวรี ชั้น 14 ถ.เพลินจิต แขวงลุมพินี เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7441, lng = 100.5448,
            phone = "02-657-4410",
            website = "https://ploenchitdigital.example.th",
            rating = 4.5, reviewCount = 92, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "pratunam_supply",
            name = "ประตูน้ำ แพคเกจจิ้ง ซัพพลาย",
            category = "ค้าปลีก",
            address = "112 ถ.ราชปรารภ แขวงมักกะสัน เขตราชเทวี กรุงเทพฯ 10400",
            lat = 13.7524, lng = 100.5411,
            phone = "02-246-8812",
            website = "https://pratunamsupply.example.th",
            rating = 4.2, reviewCount = 154, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "rama9_gadgets",
            name = "พระราม 9 โปรเกียร์ รีเทล",
            category = "ค้าปลีก",
            address = "9 ถ.พระรามที่ 9 แขวงห้วยขวาง เขตห้วยขวาง กรุงเทพฯ 10310",
            lat = 13.7582, lng = 100.5661,
            phone = "02-168-5509",
            website = "https://progear.example.th",
            rating = 4.4, reviewCount = 310, openStatus = OpenStatus.CLOSED
        ),
        SeedPlace(
            key = "ekkamai_ev",
            name = "เอกมัย อีวี เซอร์วิส เซ็นเตอร์",
            category = "ยานยนต์",
            address = "315 ซ.สุขุมวิท 63 (เอกมัย) แขวงคลองตันเหนือ เขตวัฒนา กรุงเทพฯ 10110",
            lat = 13.7327, lng = 100.5876,
            phone = "02-391-8899",
            website = "https://ekkamaiev.example.th",
            rating = 4.8, reviewCount = 189, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "vibhavadi_auto",
            name = "วิภาวดี ออโต้แคร์ แอนด์ ไทร์",
            category = "ยานยนต์",
            address = "88 ถ.วิภาวดีรังสิต แขวงจอมพล เขตจตุจักร กรุงเทพฯ 10900",
            lat = 13.8021, lng = 100.5582,
            phone = "02-512-3400",
            website = "https://vibhavadiauto.example.th",
            rating = 4.3, reviewCount = 267, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "charoen_cafe",
            name = "เจริญกรุง เทอร์เรซ คาเฟ่",
            category = "คาเฟ่",
            address = "1189 ถ.เจริญกรุง แขวงสี่พระยา เขตบางรัก กรุงเทพฯ 10500",
            lat = 13.7267, lng = 100.5149,
            phone = "086-990-1414",
            website = "https://charoenkafe.example.th",
            rating = 4.7, reviewCount = 381, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "banthat_noodle",
            name = "บรรทัดทอง บิสโทร & ก๋วยเตี๋ยวเรือ",
            category = "ร้านอาหาร",
            address = "742 ถ.บรรทัดทอง แขวงวังใหม่ เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7420, lng = 100.5228,
            phone = "082-331-7845",
            website = null,
            rating = 4.6, reviewCount = 745, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "lumphini_hub",
            name = "ลุมพินี บิสซิเนส ฮับ",
            category = "ออฟฟิศ",
            address = "1 ถ.วิทยุ แขวงลุมพินี เขตปทุมวัน กรุงเทพฯ 10330",
            lat = 13.7268, lng = 100.5446,
            phone = "02-679-2000",
            website = "https://lumphinihub.example.th",
            rating = 4.5, reviewCount = 143, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "nonthaburi_dental",
            name = "งามวงศ์วาน สไมล์ สตูดิโอ",
            category = "คลินิก",
            address = "30/4 ถ.งามวงศ์วาน ต.บางเขน อ.เมือง จ.นนทบุรี 11000",
            lat = 13.8559, lng = 100.5407,
            phone = "02-955-1900",
            website = "https://ngamwongwansmile.example.th",
            rating = 4.6, reviewCount = 112, openStatus = OpenStatus.OPEN
        ),
        SeedPlace(
            key = "onnut_retail",
            name = "อ่อนนุช คอมมูนิตี้ มาร์ท",
            category = "ค้าปลีก",
            address = "1750 ถ.สุขุมวิท แขวงพระโขนงใต้ เขตพระโขนง กรุงเทพฯ 10260",
            lat = 13.7058, lng = 100.6011,
            phone = "02-331-5520",
            website = "https://onnutmart.example.th",
            rating = 4.2, reviewCount = 214, openStatus = OpenStatus.OPEN
        )
    )

    fun placesFor(provider: ProviderType): List<NormalizedPlace> = seeds.map { s ->
        NormalizedPlace(
            id = "${provider.name.lowercase()}_${s.key}",
            name = s.name,
            category = s.category,
            address = s.address,
            lat = s.lat,
            lng = s.lng,
            phone = s.phone,
            website = s.website,
            rating = s.rating,
            reviewCount = s.reviewCount,
            openStatus = s.openStatus,
            providerSource = provider
        )
    }

    fun findById(placeId: String): NormalizedPlace? {
        val seed = seeds.firstOrNull { placeId.endsWith("_${it.key}") } ?: return null
        val providerPrefix = placeId.substringBefore("_")
        val provider = runCatching { ProviderType.valueOf(providerPrefix.uppercase()) }
            .getOrDefault(ProviderType.OSM)
        return NormalizedPlace(
            id = placeId,
            name = seed.name,
            category = seed.category,
            address = seed.address,
            lat = seed.lat,
            lng = seed.lng,
            phone = seed.phone,
            website = seed.website,
            rating = seed.rating,
            reviewCount = seed.reviewCount,
            openStatus = seed.openStatus,
            providerSource = provider
        )
    }
}
