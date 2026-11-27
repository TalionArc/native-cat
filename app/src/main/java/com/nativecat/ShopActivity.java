package com.nativecat;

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
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.growth.ShopRules;

/**
 * 상점. 사료, 간식, 실뭉치, 캣타워, 꾸미기, 냥이 방 배경을 2열 격자(GridView)로 판다. 담당: 팀원 A
 * 살 수 있는지와 사고 남는 코인은 C-10(ShopRules), 가진 것 저장은 C-11, C-12(ItemSave)가 맡는다.
 * 코인이 모자란 물건은 흐리게 보인다. 산 꾸미기는 누를 때마다 입히고 벗기고, 가진 배경은 누르면 방에 깐다.
 */
public class ShopActivity extends AppCompatActivity {

    private GameState state;
    private TextView textCoins, textSpeech;
    private CatActor shopCat;   // 3D 냥이나 지금 냥이
    private ShopAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_shop);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.shop), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int pad = Math.round(16 * getResources().getDisplayMetrics().density); // 16dp
            v.setPadding(bars.left + pad, bars.top + pad, bars.right + pad, bars.bottom + pad);
            return insets;
        });

        state = GameState.get(this);
        textCoins = findViewById(R.id.textShopCoins);
        textSpeech = findViewById(R.id.textShopSpeech);
        shopCat = Cat3DView.swapIn(findViewById(R.id.shopCat), state.cat3dOn, this::recreate);
        textCoins.setCompoundDrawablesRelativeWithIntrinsicBounds(ItemArt.icon(this, "coin", 20), null, null, null);
        textSpeech.setText("뭘 사 줄 거냥?");

        adapter = new ShopAdapter();
        GridView grid = findViewById(R.id.gridShop);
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
        } else if (result == GameState.BOUGHT) {
            shopCat.cheer();
            if (item.kind == ShopItem.FOOD) {
                textSpeech.setText("사료 " + item.amount + "개 샀다냥! 방에서 봉지를 입으로 끌어 달라냥.");
            } else if (item.kind == ShopItem.SNACK) {
                textSpeech.setText("간식이다냥! 방에서 입으로 끌어 달라냥.");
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

    /** 상점 칸을 만든다. 물건 목록은 ShopItem.ALL 이다. */
    private class ShopAdapter extends BaseAdapter {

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
            TextView name = view.findViewById(R.id.itemName);
            TextView info = view.findViewById(R.id.itemInfo);
            TextView price = view.findViewById(R.id.itemPrice);

            image.setImageDrawable(item.kind == ShopItem.BACKDROP
                    ? RoomBackdrop.thumb(view.getContext(), item.id, 64)
                    : ItemArt.icon(view.getContext(), item.id, 64));
            name.setText(item.name);
            if (item.kind == ShopItem.FOOD || item.kind == ShopItem.SNACK) {
                info.setText(item.info + "\n가진 것 " + state.count(item.gives) + "개");
            } else {
                info.setText(item.info);
            }

            boolean owned = owned(item);
            if (owned) {
                price.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null);
                if (item.isDeco()) price.setText(state.isWorn(item) ? "입는 중" : "가짐, 누르면 입기");
                else if (item.kind == ShopItem.BACKDROP)
                    price.setText(item.id.equals(state.backdrop()) ? "깔린 배경" : "가짐, 누르면 깔기");
                else price.setText("방에 있어요");
            } else {
                price.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        ItemArt.icon(view.getContext(), "coin", 16), null, null, null);
                price.setText(String.valueOf(item.price));
            }
            // 코인이 모자라면 흐리게 (이미 가진 꾸미기는 언제든 입을 수 있어서 그대로)
            view.setAlpha(owned || ShopRules.canBuy(state.coins(), item.price) ? 1f : 0.45f);
            return view;
        }
    }
}
