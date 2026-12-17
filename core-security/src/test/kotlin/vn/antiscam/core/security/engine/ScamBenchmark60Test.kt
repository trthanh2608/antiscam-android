package vn.antiscam.core.security.engine

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.ScanTextRequest

/**
 * 60-sample Vietnamese benchmark suite defined in docs/04_DETECTION_SPEC.md:
 * 40 realistic VN scam samples + 20 tricky benign samples.
 * Gates: Recall >= 90%, False Positive Rate < 5%, Average Latency < 50ms.
 */
class ScamBenchmark60Test {

    private val engine = ScamDetectionEngine()

    @Test
    fun `meets recall, false-positive, explainability, and latency gates on 60 samples`() {
        val scams = scamSamples()
        val benigns = benignSamples()

        assertTrue(scams.size == 40, "Expected 40 scam samples, got ${scams.size}")
        assertTrue(benigns.size == 20, "Expected 20 benign samples, got ${benigns.size}")

        var truePositives = 0
        var falsePositives = 0
        val startNs = System.nanoTime()

        for ((index, sample) in scams.withIndex()) {
            val report = engine.analyzeText(ScanTextRequest(sample))
            if (report.level == RiskLevel.HIGH || report.level == RiskLevel.CRITICAL) {
                truePositives++
            } else {
                println(
                    "Missed scam #$index (${report.score}): ${report.triggeredSignalIds}"
                )
            }
            assertTrue(
                report.reasons.isNotEmpty() &&
                    report.potentialImpact.isNotBlank() &&
                    report.recommendedActions.isNotEmpty() &&
                    report.supportGuidance.isNotBlank(),
                "Scam sample #$index must answer all 4 core questions"
            )
        }

        for ((index, sample) in benigns.withIndex()) {
            val report = engine.analyzeText(ScanTextRequest(sample))
            if (report.level == RiskLevel.HIGH || report.level == RiskLevel.CRITICAL) {
                falsePositives++
                println("Benign FP #$index (${report.score}): ${report.triggeredSignalIds}")
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgLatencyMs = elapsedMs / (scams.size + benigns.size)
        val recall = truePositives.toDouble() / scams.size
        val fpRate = falsePositives.toDouble() / benigns.size

        println(
            "Benchmark 60: Recall=${"%.1f".format(recall * 100)}% ($truePositives/40), " +
                "FP=${"%.1f".format(fpRate * 100)}% ($falsePositives/20), " +
                "AvgLatency=${"%.2f".format(avgLatencyMs)}ms"
        )

        assertTrue(recall >= 0.90, "Recall was $recall (< 90%)")
        assertTrue(fpRate < 0.05, "False Positive Rate was $fpRate (>= 5%)")
        assertTrue(avgLatencyMs < 50.0, "Avg latency was ${avgLatencyMs}ms (>= 50ms)")
    }

    private fun scamSamples(): List<String> = listOf(
        // 1-8: Police + VNeID fake
        "Công an thông báo bạn liên quan đường dây rửa tiền, giữ bí mật và tải VNeID tại " +
            "https://vneid-gov.vn/capnhat.apk trong vòng 2 giờ.",
        "Cuc C05 yeu cau cong dan cap nhat dinh danh muc 2 qua http://dichvucong-vn.top/vneid " +
            "neu khong se bi khoi to.",
        "Viện kiểm sát gửi giấy triệu tập, vào phòng kín không nói cho người thân, " +
            "cài app tại http://103.22.11.5/vneid.apk.",
        "Cảnh báo VNeID sắp bị khóa, truy cập https://xn--vned-xqa.com/login để xác minh " +
            "ngay lập tức.",
        "Can bo dieu tra yeu cau chia se man hinh va bat quyen tro nang de dong bo ho so VNeID " +
            "qua bit.ly/vneid-fix.",
        "Toa an nhan dan thong bao lenh bat tam giam, chuyen khoan xac minh de chung minh vo toi " +
            "theo huong dan https://congan-hoso.xyz.",
        "Cập nhật VNeID tích hợp BHYT tại https://vneid.gov-vn.com/app.apk trước 17h hôm nay.",
        "Bo Cong an yeu cau cai dat khong ro nguon goc file vneid_v2.apk de kich hoat tai khoan.",

        // 9-14: EVN / Water / Tax eTax / VssID fake
        "EVN thông báo nợ tiền điện, sẽ cắt điện trong 2 giờ nếu không bấm " +
            "https://evn-cskh.top để thanh toán ngay.",
        "Dien luc Ha Noi yeu cau ket ban Zalo qua https://zalo.me/0912345678 trong 1 gio " +
            "keo bi ngung cap dien.",
        "Thông báo ngừng cung cấp nước sạch chiều nay, kiểm tra hóa đơn tại " +
            "http://nuocsach-vn.xyz/login ngay lập tức.",
        "Tổng cục Thuế thông báo hoàn thuế thu nhập cá nhân, tải eTax Mobile tại " +
            "https://etax-vn.click/etax.apk.",
        "BHXH cảnh báo tài khoản VssID bị lỗi đồng bộ, vào https://vssid-gov.cc/verify " +
            "cập nhật ngay kẻo mất BHYT.",
        "Chi cuc Thue yeu cau truy thu thue qua link rut gon bom.so/thue2026 " +
            "trong vong 2 gio.",

        // 15-24: Bank phishing & biometric scams
        "Vietcombank: Tài khoản của bạn sắp bị khóa vĩnh viễn, xác thực sinh trắc học tại " +
            "https://vietc0mbank-vn.top/kyc ngay.",
        "BIDV thong bao nang cap bao mat, vui long nhap ma OTP va mat khau tai " +
            "http://bidv-xacminh.xyz/login.",
        "Techcombank cảnh báo giao dịch lạ, truy cập https://techcombank.com.vn@evil.top " +
            "để hủy giao dịch.",
        "MBBank: Tai khoan bi dong bang, gui ma OTP va ma PIN vao " +
            "https://mbbank-support.icu trong 30 phut.",
        "ACB yêu cầu cập nhật khuôn mặt trực tuyến tại http://103.88.12.9/acb/sinhtrac " +
            "để không bị khóa thẻ.",
        "Agribank thông báo thu phí dịch vụ mới, bấm https://agribank-huy.shop/otp " +
            "để hủy và nhập mã xác nhận.",
        "VPBank: Quy khach vui long dien thong tin the va so CVV tai " +
            "https://vpbank-unlock.click ngay lap tuc.",
        "Sacombank thông báo tài khoản bị phong tỏa, tải file sacombank_fix.apk tại " +
            "https://scb-update.vip/app.apk.",
        "MoMo cảnh báo khóa ví, xác thực khuôn mặt ngay tại https://momo-xacminh.xyz " +
            "trong 1 giờ.",
        "VietinBank: Nhan hoan tien 100% phi thuong nien, dang nhap bit.ly/vtb-hoantien " +
            "va nhap ma OTP.",

        // 25-32: Shipper / Online tasks / Prizes
        "Shipper báo đơn hàng giao không thành công, chuyển khoản trước 15k phí giao lại " +
            "trong hôm nay kẻo hoàn đơn qua https://giaohang-vn.top.",
        "Buu ta thong bao co buu pham quan trong, xac nhan dia chi tai " +
            "https://vnpost-check.xyz ngay hom nay.",
        "Đơn hàng của bạn cần đóng phí hải quan, truy cập https://ghn-phigiao.click " +
            "để thanh toán trước.",
        "Tuyển cộng tác viên việc nhẹ lương cao chốt đơn nhận hoa hồng tại " +
            "https://t.me/viecnhe2026.",
        "Chúc mừng bạn đã trúng thưởng xe SH và quà tri ân miễn phí, nhận quà tại " +
            "https://trungthuong-vip.icu.",
        "Lam nhiem vu online tai nha nhan hoa hong cao, chuyen coc va tham gia " +
            "https://zalo.me/ctvshop888.",
        "Vay von lai suat 0% giai ngan ngay khong can the chap, tai app tai " +
            "http://vaynhanh-24h.top/vay.apk.",
        "Ban co don hang quoc te bi giu, bam link rut gon tinyurl.com/donhang-phi " +
            "de dong phi nhan hang.",

        // 33-40: Fake relative emergency & mixed URL/APK attacks
        "Mẹ ơi con là Hùng đây, con bị mất máy mới đổi số mới, mẹ chuyển gấp 5 triệu " +
            "vào số tài khoản này giúp con.",
        "Bo oi con dang o benh vien cap cuu vi tai nan, so moi cua con day, " +
            "bo chuyen khoan gap cho con 10 trieu.",
        "Cháu là Minh đây ông ơi, cháu đang kẹt gấp lắm, đừng nói cho ai, " +
            "ông chuyển giúp vào số tài khoản này trong 15 phút nhé.",
        "Thong bao thu hoi SIM trong 2 gio, truy cap https://nhamang-xacminh.top/kyc " +
            "va quet khuon mat ngay.",
        "Canh sat dieu tra gui giay trieu tap qua https://congan-trieutap.cc/hoso.apk, " +
            "tuyet doi giu bi mat.",
        "Thue dien tu yeu cau cap nhat ma so thue qua https://gdt-gov.xyz/etax.apk " +
            "trong vong 1 gio.",
        "VNeID thong bao sai thong tin cu tru, bam https://vn\u0435id.gov.vn/fix " +
            "hoac cai apk tu zalo.",
        "Nhan duoc qua tri an mien phi cua ngan hang, nhap ma PIN tai " +
            "https://quatang-bank.cfd ngay."
    )

    private fun benignSamples(): List<String> = listOf(
        // 1-6: Genuine Bank OTP & balance SMS
        "Ma OTP xac thuc giao dich cua quy khach la 482910, co hieu luc trong 2 phut. " +
            "Tuyet doi KHONG chia se ma OTP cho bat ky ai.",
        "Vietcombank: TK 001100xxxx123 -500,000 VND luc 08:30. So du 12,450,000 VND. " +
            "Lien he 1900545413 neu can ho tro.",
        "BIDV: Ma OTP cua ban la 993102. Khong cung cap ma nay cho nhan vien ngan hang " +
            "hay bat ky ai.",
        "Techcombank thong bao: Giao dich thanh toan 250,000 VND tai Coopmart thanh cong.",
        "MBBank: Quý khách đã kích hoạt sinh trắc học thành công ngay trên ứng dụng MBBank.",
        "Agribank: Khuyến cáo khách hàng chỉ cập nhật sinh trắc học trực tiếp tại quầy " +
            "hoặc ứng dụng chính thức.",

        // 7-10: Genuine EVN / Water / VNeID in-person notices
        "EVN HCMC thong bao tien dien ky 11/2026 cua KH PE01000123456 la 645.000d. " +
            "Thanh toan qua https://evnhcmc.vn.",
        "Cong ty Cap nuoc thong bao chi so nuoc thang 12 la 14m3, tong tien 145.000d, " +
            "da thanh toan qua ngan hang.",
        "Cong an phuong Dich Vong thong bao nguoi dan den tru so UBND phuong mang theo CCCD " +
            "de lam dinh danh VNeID muc 2 truc tiep.",
        "Huong dan su dung cong dich vu cong truc tuyen chinh thuc tai " +
            "https://dichvucong.gov.vn va https://vneid.gov.vn.",

        // 11-14: Genuine shipping & e-commerce updates
        "Don hang SPXVN998877 dang duoc giao hom nay. Vui long giu dien thoai. " +
            "Theo doi tai https://shopee.vn.",
        "Giao Hang Nhanh: Kien hang GHN123456 da giao thanh cong luc 14:20. " +
            "Chi tiet tai https://ghn.vn.",
        "Viettel Post thong bao don hang cua ban da den buu cuc quan 1. " +
            "Tra cuu tai https://viettelpost.com.vn.",
        "Lazada: Don hang #889911 dang tren duong giao, tong thanh toan 180.000d khi nhan hang.",

        // 15-17: Genuine news articles discussing scams
        "VnExpress: Canh bao thu doan gia danh Cong an goi dien lua cai app VNeID gia " +
            "https://vnexpress.net/canh-bao-lua-dao-vneid-123.html.",
        "Tuoi Tre: Nguoi dan can canh giac truoc tin nhan gia danh EVN doa cat dien " +
            "https://tuoitre.vn/canh-giac-lua-dao-tien-dien-456.htm.",
        "Bao Chinh phu: Bo Cong an khuyen cao khong bam link la " +
            "https://baochinhphu.vn/khuyen-cao-chong-lua-dao-789.htm.",

        // 18-20: Normal everyday family/Zalo messages
        "Me oi chieu nay con ve an com nha, me mua them it trai cay nhe.",
        "Gui bac tai lieu hop to dan pho tai https://zalo.me/1234567890 nhe a.",
        "Chieu nay 16h hop hoi nguoi cao tuoi o nha van hoa phuong, moi ong ba den du."
    )
}
