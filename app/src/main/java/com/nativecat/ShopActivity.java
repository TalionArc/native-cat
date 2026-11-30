package com.nativecat;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;
import com.nativecat.growth.ShopRules;

/**
 * 상점. 사료, 간식, 실뭉치, 캣타워, 꾸미기, 냥이 방 배경을 2열 격자(GridView)로 판다. 담당: 팀원 A
 * 살 수 있는지와 사고 남는 코인은 C-10(ShopRules), 가진 것 저장은 C-11, C-12(ItemSave)가 맡는다.
 * 코인이 모자란 물건은 그림만 흐리게 하고 가격 아래에 몇 코인 모자란지 쓴다. 누르면 퀴즈로 가는 띠가 뜬다.
 * 칸 높이는 가장 긴 칸에 모두 맞춘다(GridView 는 다음 줄을 맨 오른쪽 칸 밑에 놓아서, 맞추지 않으면 왼쪽 칸이 길 때 겹친다).
 * 산 꾸미기는 누를 때마다 입히고 벗기고, 가진 배경은 누르면 방에 깐다.
 */
public class ShopActivity extends AppCompatActivity {

    private GameState state;
    private TextView textCoins, textSpeech;
    private CatActor shopCat;   // 3D 냥이나 지금 냥이
    private ShopAdapter adapter;
    private GridView grid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_shop);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.shop), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int pad = Math.round(16 * getResources().getDisplayMetrics().density); // 16dp
            // 아래 여백은 격자 안쪽에 줘서(clipToPadding=false) 칸이 내비게이션 바 위에서 평평하게 잘리지 않게 한다
            v.setPadding(bars.left + pad, bars.top + pad, bars.right + pad, 0);
            findViewById(R.id.gridShop).setPadding(0, 0, 0, bars.bottom + pad);
            return insets;
        });

        state = GameState.get(this);
        textCoins = findViewById(R.id.textShopCoins);
        textSpeech = findViewById(R.id.textShopSpeech);
        shopCat = Cat3DView.swapIn(findViewById(R.id.shopCat), state.cat3dOn, this::recreate);
        textCoins.setCompoundDrawablesRelativeWithIntrinsicBounds(ItemArt.icon(this, "coin", 20), null, null, null);
        textSpeech.setText("뭘 사 줄 거냥?");

        adapter = new ShopAdapter();
        grid = findViewById(R.id.gridShop);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> tapped(ShopItem.ALL.get(position)));
        refresh();
    }

    private void refresh() {
        textCoins.setText(String.valueOf(state.coins()));
        shopCat.setStage(state.shownStage());
        shopCat.setMood(state.mood());
        shopCat.setOutfit(state.wearHead, state.wearNeck);
        adapter.notifyDataSetChanged();
    }

    private boolean owned(ShopItem item) {
        return state.owns(item);
    }

    private void tapped(ShopItem item) {
        if (owned(item)) {
            if (item.kind == ShopItem.BACKDROP) {
                if (item.id.equals(state.backdrop())) {
                    textSpeech.setText("지금 " + item.name + " 배경이다냥.");
                } else {
                    state.useBackdrop(item);
                    RoomBackdrop.prerender(item.id); // 방에 돌아가면 바로 보이게 미리 그려 둔다
                    shopCat.cheer();
                    textSpeech.setText(item.name + " 배경으로 바꿨다냥!");
                }
            } else if (item.isDeco()) {
                state.toggleWear(item);
                if (state.isWorn(item)) {
                    shopCat.cheer();
                    textSpeech.setText(item.name + " 다시 입었다냥!");
                } else {
                    textSpeech.setText(item.name + " 벗었다냥.");
                }
            } else if (item.kind == ShopItem.ROOM) {
                textSpeech.setText("캣타워는 방에 있다냥. 누르면 올라간다냥!");
            } else {
                textSpeech.setText("실뭉치는 방에 있다냥. 눌러서 같이 놀자냥!");
            }
            refresh();
            return;
        }

        int result = state.buy(item);
        if (result == GameState.NOT_ENOUGH) {
            textSpeech.setText("코인이 모자라다냥. 퀴즈 풀고 오자냥!");
            showQuizShortcut(item.price - state.coins());
        } else if (result == GameState.BOUGHT) {
            shopCat.cheer();
            Sfx.get(this).play(Sfx.COIN); // 짤랑
            if (item.kind == ShopItem.FOOD) {
                textSpeech.setText("사료 " + item.amount + "개 샀다! 방에서 봉지를 입으로 끌어 주는 거다냥.");
            } else if (item.kind == ShopItem.SNACK) {
                textSpeech.setText("간식이다! 방에서 입으로 끌어 달라냥.");
            } else if (item.kind == ShopItem.TOY) {
                textSpeech.setText("실뭉치다냥! 방에 놓아 뒀다냥.");
            } else if (item.kind == ShopItem.ROOM) {
                textSpeech.setText("캣타워다냥! 공부할수록 높아진다냥.");
            } else if (item.kind == ShopItem.BACKDROP) {
                RoomBackdrop.prerender(item.id);
                textSpeech.setText(item.name + " 배경을 깔았다냥!");
            } else {
                textSpeech.setText(item.name + " 어울리냥?");
            }
        }
        refresh();
    }

    // 코인이 모자랄 때 아래에 띠를 띄워 바로 퀴즈로 가게 한다. 상점은 닫아서 퀴즈를 마치면 냥이 방으로 돌아간다.
    private void showQuizShortcut(int need) {
        Snackbar bar = Snackbar.make(grid, "코인이 " + need + "개 더 있어야 살 수 있어요", Snackbar.LENGTH_LONG)
                .setAction("퀴즈 풀러 가기", v -> {
                    startActivity(new Intent(this, QuizActivity.class));
                    finish();
                });
        bar.setBackgroundTint(ContextCompat.getColor(this, R.color.ink));
        bar.setTextColor(ContextCompat.getColor(this, R.color.cream));
        bar.setActionTextColor(ContextCompat.getColor(this, R.color.peach));
        bar.show();
    }

    /** 상점 칸을 만든다. 물건 목록은 ShopItem.ALL 이다. */
    private class ShopAdapter extends BaseAdapter {

        // GridView 는 다음 줄을 그 줄 맨 오른쪽 칸 밑에 놓아서, 왼쪽 칸이 더 길면 아래 줄과 겹친다.
        // 그래서 칸을 모두 가장 긴 칸의 높이로 맞춘다. 줄 수는 폰 폭, 글자 크기, 가진 코인에 따라 달라서 그때마다 잰다.
        private View probe;             // 높이만 재는 칸(화면에는 붙이지 않는다)
        private int measuredWidth = -1; // 이 칸 폭으로 잰 높이가 cardHeight 다(-1 이면 다시 잰다)
        private int cardHeight;
        private boolean anyNeed;        // 코인이 모자란 칸이 하나라도 있으면 모든 칸에 그 줄 자리를 둬서 가격 줄을 맞춘다

        ShopAdapter() {
            anyNeed = anyNeed();
        }

        @Override
        public void notifyDataSetChanged() {
            anyNeed = anyNeed();
            measuredWidth = -1;
            super.notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return ShopItem.ALL.size();
        }

        @Override
        public Object getItem(int position) {
            return ShopItem.ALL.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView != null ? convertView
                    : LayoutInflater.from(parent.getContext()).inflate(R.layout.item_shop, parent, false);
            ShopItem item = ShopItem.ALL.get(position);
            ImageView image = view.findViewById(R.id.itemImage);
            image.setImageDrawable(item.kind == ShopItem.BACKDROP
                    ? RoomBackdrop.thumb(view.getContext(), item.id, 64)
                    : ItemArt.icon(view.getContext(), item.id, 64));
            // 코인이 모자라면 그림만 흐리게 한다(글자는 읽히게 둔다). 이미 가진 꾸미기는 언제든 입을 수 있어서 그대로.
            boolean cantBuy = !owned(item) && !ShopRules.canBuy(state.coins(), item.price);
            image.setAlpha(cantBuy ? 0.4f : 1f);
            fill(view, item);
            view.setMinimumHeight(cardHeight());
            return view;
        }

        // 살 때 모자란 코인. 이미 가졌거나 살 수 있으면 0
        private int need(ShopItem item) {
            if (owned(item) || ShopRules.canBuy(state.coins(), item.price)) return 0;
            return Math.max(0, item.price - state.coins());
        }

        private boolean anyNeed() {
            for (ShopItem item : ShopItem.ALL) {
                if (need(item) > 0) return true;
            }
            return false;
        }

        // 그림 말고 이름, 설명, 가격, 모자란 코인을 채운다. 높이를 잴 때도 이것만 쓴다(그림 칸은 크기가 정해져 있다).
        private void fill(View view, ShopItem item) {
            TextView name = view.findViewById(R.id.itemName);
            TextView info = view.findViewById(R.id.itemInfo);
            TextView price = view.findViewById(R.id.itemPrice);
            TextView needLine = view.findViewById(R.id.itemNeed);
            name.setText(item.name);
            if (item.kind == ShopItem.FOOD || item.kind == ShopItem.SNACK) {
                info.setText(item.info + "\n가진 것 " + state.count(item.gives) + "개");
            } else {
                info.setText(item.info);
            }
            if (owned(item)) {
                price.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null);
                if (item.isDeco()) price.setText(state.isWorn(item) ? "입는 중" : "누르면 입어요");
                else if (item.kind == ShopItem.BACKDROP)
                    price.setText(item.id.equals(state.backdrop()) ? "깔린 배경" : "누르면 깔아요");
                else price.setText("방에 있어요");
            } else {
                price.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        ItemArt.icon(view.getContext(), "coin", 16), null, null, null);
                price.setText(String.valueOf(item.price));
            }
            int need = need(item);
            needLine.setText(need > 0 ? need + "코인 모자라요" : "");
            needLine.setVisibility(need > 0 ? View.VISIBLE : anyNeed ? View.INVISIBLE : View.GONE);
        }

        private int cardHeight() {
            int width = grid.getColumnWidth();
            if (width <= 0) return 0;
            if (width != measuredWidth) {
                if (probe == null) {
                    probe = LayoutInflater.from(grid.getContext()).inflate(R.layout.item_shop, grid, false);
                }
                int widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
                int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
                int tallest = 0;
                for (ShopItem item : ShopItem.ALL) {
                    fill(probe, item);
                    probe.measure(widthSpec, heightSpec);
                    tallest = Math.max(tallest, probe.getMeasuredHeight());
                }
                cardHeight = tallest;
                measuredWidth = width;
            }
            return cardHeight;
        }
    }
}
