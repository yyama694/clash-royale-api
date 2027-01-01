package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;

import java.util.List;

/**
 * プレイヤーと、その対戦履歴。対戦履歴だけ取れなかったときは battleLog が null になり、failure に理由が入る。
 */
public record PlayerWithBattles(PlayerResponse player, List<BattleLogEntry> battleLog,
        ClashRoyaleApiException failure) {
}
