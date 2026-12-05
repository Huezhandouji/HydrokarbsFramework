package com.hydrokarbs.event.builtin;

import org.bukkit.entity.Player;

/**
 * 玩家事件：玩家管理器按本类型路由（名册内玩家的全部 HkPlayerEvent）。
 * <p>声明为接口而非抽象类：Bukkit 转发事件受单继承限制只能继承 HkBukkitForwardedEvent 系列基类，
 * 接口才能让它们同时是玩家事件。rawPlayer 因此由各事件自行持有并经 {@link #getRawPlayer()} 暴露。
 */
public interface HkPlayerEvent {

    Player getRawPlayer();

}
