package com.example.clashroyaleapi.web.view;

/**
 * 世界の上位1000人に入ったことがある印。label は名前の横に出す短い文言(「世界123位」「元世界45位」)、
 * title はマウスを載せたときの説明(今シーズンの最高順位か、どのシーズンの最終順位か)。
 */
public record WorldRankMarkView(String label, String title) {
}
