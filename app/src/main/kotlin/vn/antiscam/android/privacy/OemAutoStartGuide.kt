package vn.antiscam.android.privacy

data class OemGuideItem(
    val id: String,
    val brandName: String,
    val steps: List<String>
)

/**
 * Plain-Vietnamese Auto-start & battery optimization guides so OEM systems
 * do not kill background anti-scam protection. Pure Kotlin for easy unit testing.
 */
object OemAutoStartGuide {

    val GUIDES: List<OemGuideItem> = listOf(
        OemGuideItem(
            id = "samsung",
            brandName = "Samsung",
            steps = listOf(
                "Vào Cài đặt → Chăm sóc thiết bị → Pin → Giới hạn sử dụng nền.",
                "Mở 'Ứng dụng không bao giờ nghỉ' và thêm Lá Chắn Gia Đình.",
                "Vào Thông tin ứng dụng → Pin → chọn 'Không hạn chế'."
            )
        ),
        OemGuideItem(
            id = "xiaomi",
            brandName = "Xiaomi / Redmi",
            steps = listOf(
                "Vào Cài đặt → Ứng dụng → Quản lý ứng dụng → Lá Chắn Gia Đình.",
                "Bật mục 'Tự khởi chạy' (Auto-start).",
                "Mở 'Tiết kiệm pin' → chọn 'Không hạn chế'."
            )
        ),
        OemGuideItem(
            id = "oppo",
            brandName = "Oppo / Realme",
            steps = listOf(
                "Vào Cài đặt → Pin → Tối ưu hóa pin / Hoạt động nền.",
                "Cho phép Lá Chắn Gia Đình 'Chạy nền' và 'Tự động khởi chạy'.",
                "Khóa ứng dụng trong màn hình Đa nhiệm để tránh vuốt nhầm."
            )
        ),
        OemGuideItem(
            id = "vivo",
            brandName = "Vivo",
            steps = listOf(
                "Vào Cài đặt → Pin → Mức tiêu thụ pin nền cao.",
                "Bật cho phép chạy nền đối với Lá Chắn Gia Đình.",
                "Mở iManager → Quản lý ứng dụng → Tự khởi chạy → Bật ứng dụng."
            )
        ),
        OemGuideItem(
            id = "generic",
            brandName = "Android khác",
            steps = listOf(
                "Vào Cài đặt → Ứng dụng → Lá Chắn Gia Đình → Pin.",
                "Chọn chế độ 'Không hạn chế' để ứng dụng bảo vệ liên tục sau khi khóa máy."
            )
        )
    )
}
