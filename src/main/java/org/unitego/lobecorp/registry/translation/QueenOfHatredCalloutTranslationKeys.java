package org.unitego.lobecorp.registry.translation;

import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;

import java.util.List;
import java.util.Map;

public interface QueenOfHatredCalloutTranslationKeys {
	Map<CalloutEvent, List<String>> BY_EVENT = Map.ofEntries(
			Map.entry(CalloutEvent.ENGAGE, List.of(
					register("engage.1", "In the name of love and justice, I shall protect this world!", "以爱与正义之名，我将守护这片世界！"),
					register("engage.2", "Ah, has a villain finally appeared who needs to be punished?", "啊，终于有需要被惩戒的恶徒出现了吗？"),
					register("engage.3", "Fear not! A magical girl has answered your call♪", "不必害怕，魔法少女已回应呼唤而来♪"),
					register("engage.4", "As long as there is evil in the world, someone will always need me!", "只要世上还有邪恶，我就会永远被需要着！"),
					register("engage.5", "Allow me to put an elegant end to this chaos♪", "让我来为这片混乱划上优雅的句号吧♪")
			)),
			Map.entry(CalloutEvent.PHASE_ONE_MONOLOGUE, List.of(
					register("phase_one_monologue.1", "Peace is lovely… but without villains, who would call for me?", "和平固然美好……可若没有恶徒，谁还会呼唤我呢？"),
					register("phase_one_monologue.2", "As long as I keep fighting, everyone will keep watching me, right♪", "只要我在战斗，大家就会看着我吧♪"),
					register("phase_one_monologue.3", "A magical girl's duty is to cleanse the world of all evil.", "魔法少女的职责，就是将一切邪恶涤荡干净。"),
					register("phase_one_monologue.4", "Justice is here as always. The stars are watching over us.", "正义从未缺席，星辰正注视着这里。"),
					register("phase_one_monologue.5", "Please rely on me a little more… I am the embodiment of justice, after all.", "请再多依靠我一点吧……我可是正义的化身呀。"),
					register("phase_one_monologue.6", "Villain, do give me a stage on which to prove my justice!", "恶徒啊，请务必成为我证明正义的舞台！")
			)),
			Map.entry(CalloutEvent.MARK_VILLAIN, List.of(
					register("mark_villain.1", "It's you, isn't it? You're the chosen villain!", "就是你呢——被选中的『恶徒』！"),
					register("mark_villain.2", "Evil has nowhere to hide. Face the gaze of justice!", "罪恶无所遁形，接受正义的注视吧！"),
					register("mark_villain.3", "Found you! You're the villain who must be punished!", "找到了！你就是必须被惩戒的『恶徒』！"),
					register("mark_villain.4", "You're the cause of all this trouble. Stand trial, villain!", "一切祸端皆因你而起——恶徒，受审吧！")
			)),
			Map.entry(CalloutEvent.PHASE_ONE_SPELL, List.of(
					register("phase_one_spell.1", "Justice shall prevail!", "正义必将得胜！"),
					register("phase_one_spell.2", "O stars, shine upon this evil and purify it!", "星辰啊，照亮并净化眼前的邪恶吧！"),
					register("phase_one_spell.3", "Take this blow, delivered with love♪", "请收下满怀爱意的一击♪"),
					register("phase_one_spell.4", "In the name of justice, judgment falls!", "以正义之名，裁决降临！"),
					register("phase_one_spell.5", "Begone, evil! Starlight shall never lose its shine!", "邪恶退散——星辉永不蒙尘！"),
					register("phase_one_spell.6", "Repent in the light of love♪", "在爱的光芒下忏悔吧♪")
			)),
			Map.entry(CalloutEvent.PHASE_ONE_LASER, List.of(
					register("phase_one_laser.1", "In the name of love and justice, all evil shall vanish into starlight!", "以爱与正义之名——一切邪恶都将归于星光！"),
					register("phase_one_laser.2", "Behold the ultimate radiance of love and justice!", "见证爱与正义的终极辉光吧！"),
					register("phase_one_laser.3", "Let every sin be washed away, here and now!", "所有罪孽，在此刻彻底净化！")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_TRANSITION, List.of(
					register("phase_two_transition.1", "Why… why doesn't anyone need me anymore…?", "为什么……为什么大家都不再需要我了……？"),
					register("phase_two_transition.2", "If there aren't any villains, then why do I even exist?!", "如果没有恶徒的话，我存在的意义又是什么啊！！"),
					register("phase_two_transition.3", "No, no, no! You're all villains!!", "不对、不对不对！你们全都是恶徒——！！！"),
					register("phase_two_transition.4", "I've been protecting the world all this time… why are you abandoning me?!", "我明明一直在保护世界……为什么要抛弃我？！"),
					register("phase_two_transition.5", "Love… hate… I can't tell them apart. It's all boiling over!!", "爱……恨……分不清了、全都沸腾起来了！！")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_SWEEP_BURST, List.of(
					register("phase_two_sweep_burst.1", "In the name of love and hate, I'll wipe this filthy battlefield away!!", "以爱与恨之名——将这片肮脏的战场彻底抹去吧！！"),
					register("phase_two_sweep_burst.2", "If there are villains everywhere, I'll burn it all to the ground!!", "既然到处都是恶徒，那就由我把一切化为焦土！！"),
					register("phase_two_sweep_burst.3", "Don't hide! Don't run! We'll all perish beneath the last stars!!", "别躲、别跑！在终末的星穹下一起毁灭吧！！"),
					register("phase_two_sweep_burst.4", "Nobody is innocent! All of you, disappear!!", "没有人是无辜的——全都给我消失！！")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_MONOLOGUE, List.of(
					register("phase_two_monologue.1", "Why won't you praise me? Why aren't you afraid of me?!", "为什么不称赞我？为什么不害怕我？！"),
					register("phase_two_monologue.2", "If I get rid of all the bad people, everyone will love me again, right?!", "只要消灭所有坏人，大家就会重新爱我的，对吧？！"),
					register("phase_two_monologue.3", "Too loud, too loud! My head is full of screaming!!", "好吵、好吵好吵！脑子里全是尖叫声！！"),
					register("phase_two_monologue.4", "I'm a magical girl… I am justice… why are my hands shaking…?", "我是魔法少女……我是正义……为什么手在发抖……"),
					register("phase_two_monologue.5", "Nobody needs a hero in peacetime… then I'll bring about despair myself!", "没有人需要和平里的英雄……那我就亲手制造绝望！"),
					register("phase_two_monologue.6", "Hee hee… now you'll never be able to look away, will you?", "嘻嘻……这样你们就永远无法移开视线了吧？")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_ATTACK, List.of(
					register("phase_two_attack.1", "Don't run! A villain should take their punishment quietly!!", "别逃啊！恶徒就该乖乖接受惩戒！！"),
					register("phase_two_attack.2", "I'm saving the world… so why are you fighting back?!", "我明明是在拯救世界……为什么还要反抗我？！"),
					register("phase_two_attack.3", "You're all bad people… every last one of you must be purified!!", "全都是坏人……一个不留，全都要净化掉！！"),
					register("phase_two_attack.4", "If I destroy you all, peace will return… right? Right?!", "只要把你们全部消灭，和平就会回来了吧……对吧？！"),
					register("phase_two_attack.5", "Die, die, die! Villains don't deserve to breathe!!", "去死去死去死！恶徒根本不配呼吸！！"),
					register("phase_two_attack.6", "I'll crush you with starlight, bones and all!!", "连同你的骨头一起，用星光碾碎！！")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_BREATHER, List.of(
					register("phase_two_breather.1", "Ah… my head hurts… I can't tell love from hate anymore…", "哈啊……头好痛……爱和恨，已经分不清了……"),
					register("phase_two_breather.2", "No… I'm on the side of justice… aren't I…?", "不对……我才是正义的一方……没错吧……？"),
					register("phase_two_breather.3", "Hah… hah… why can't I stop crying…?", "呼……呼……为什么眼泪停不下来……"),
					register("phase_two_breather.4", "Don't look at me like that… I'm not a monster…", "别用那种眼神看我……我不是怪物……")
			)),
			Map.entry(CalloutEvent.PHASE_TWO_LASER, List.of(
					register("phase_two_laser.1", "Love, hate, whatever it is, let it all turn to ash!!", "爱也好、恨也罢——全都给我化作灰烬吧！！"),
					register("phase_two_laser.2", "In the name of love and hate, I'll burn right through this false world!!", "以爱与恨之名——把这虚假的世界烧穿！！"),
					register("phase_two_laser.3", "Blast it all to pieces, my sanity included!!", "连同我的理智一起，彻底轰碎吧！！")
			)),
			Map.entry(CalloutEvent.PHASE_THREE_TRANSITION, List.of(
					register("phase_three_transition.1", "If the world doesn't need a hero… I'll become the monster that destroys it.", "既然世界不需要英雄……那我就成为毁灭世界的怪物好了。"),
					register("phase_three_transition.2", "I'll devour everything, including this false justice!!", "连同这虚假的正义一起，全部吞噬殆尽！！"),
					register("phase_three_transition.3", "No more love, no one left to protect… only pure hatred!!", "不再有爱，不再有守护……只剩纯粹的憎恶！！"),
					register("phase_three_transition.4", "Look at the calamity you brought upon yourselves!!", "看看你们亲手造就的灾厄吧——！！！"),
					register("phase_three_transition.5", "It all ends here. No one will be spared!!", "一切终结于此，无人得以幸免！！")
			)),
			Map.entry(CalloutEvent.PHASE_THREE_WHISPER, List.of(
					register("phase_three_whisper.1", "…Hatred… tear… everything apart…", "……憎恶……全部……撕碎……"),
					register("phase_three_whisper.2", "No love… no justice… only destruction…", "没有爱……也没有正义……只剩毁灭……"),
					register("phase_three_whisper.3", "Villains… you're all villains…!!", "恶徒……全都是恶徒……！！"),
					register("phase_three_whisper.4", "Devour… crush… turn it all to nothing…", "吞噬……碾碎……化作虚无……"),
					register("phase_three_whisper.5", "The world doesn't need me… then it can die with me…", "世界不需要我……那就一起陪葬……"),
					register("phase_three_whisper.6", "…Aaaah! Everyone has to die…!!", "……啊啊啊啊——全都要死……！！"),
					register("phase_three_whisper.7", "The end… is here…", "终末……降临……")
			))
	);

	private static String register(String suffix, String english, String chinese) {
		return TranslationRegistry.register("callout.lobecorp.the_queen_of_hatred." + suffix, english, chinese);
	}
}
