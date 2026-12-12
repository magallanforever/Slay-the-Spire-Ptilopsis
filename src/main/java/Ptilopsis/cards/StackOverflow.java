package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadNetwork;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class StackOverflow extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(StackOverflow.class.getSimpleName());

    public StackOverflow() {
        super(ID, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ALL_ENEMY);
        this.damage = this.baseDamage = 10;
        this.isMultiDamage = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        DamageInfo.DamageType damageType = this.damageTypeForTurn;
        int[] repeatDamage = this.multiDamage.clone();
        addToBot(new DamageAllEnemiesAction(player, this.multiDamage.clone(), damageType,
                AbstractGameAction.AttackEffect.BLUNT_HEAVY));
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                if (this.isDone) {
                    return;
                }
                this.isDone = true;
                if (player.isDead || player.isDeadOrEscaped() || !CombatCardCounter.isCombatActive()
                        || AbstractDungeon.getCurrRoom().isBattleEnding()) {
                    return;
                }
                if (ThreadNetwork.forPlayer(player).destructLeftmost()) {
                    addToBot(new DamageAllEnemiesAction(player, repeatDamage, damageType, AttackEffect.BLUNT_HEAVY));
                }
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(4);
        }
    }
}
