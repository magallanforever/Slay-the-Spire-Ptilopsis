package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.HoolheyakPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Hoolheyak extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Hoolheyak.class.getSimpleName());

    public Hoolheyak() {
        super(ID, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
        this.isMultiDamage = true;
        this.damage = this.baseDamage = 6;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamageToAll(player, AttackEffect.SLASH_HORIZONTAL);
        addToBot(new ApplyPowerAction(player, player, new HoolheyakPower(player, this.magicNumber), this.magicNumber));
        addToBot(new EndTurnSafelyAction(player));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(2);
            upgradeMagicNumber(1);
        }
    }

    private static final class EndTurnSafelyAction extends AbstractGameAction {
        private final AbstractPlayer player;

        private EndTurnSafelyAction(AbstractPlayer player) {
            this.player = player;
        }

        @Override
        public void update() {
            if (this.isDone) {
                return;
            }
            this.isDone = true;
            if (this.player == null || this.player.endTurnQueued || this.player.isEndingTurn
                    || AbstractDungeon.actionManager == null || AbstractDungeon.actionManager.turnHasEnded) {
                return;
            }
            if (AbstractDungeon.overlayMenu != null && AbstractDungeon.overlayMenu.endTurnButton != null) {
                AbstractDungeon.actionManager.callEndTurnEarlySequence();
            } else {
                this.player.endTurnQueued = true;
            }
        }
    }
}
