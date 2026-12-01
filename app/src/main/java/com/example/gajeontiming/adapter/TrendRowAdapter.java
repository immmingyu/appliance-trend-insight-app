package com.example.gajeontiming.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gajeontiming.R;
import com.example.gajeontiming.model.TrendItem;
import com.example.gajeontiming.ui.ProductImages;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 홈 C4 시안: 트렌드를 한 카드 안의 같은 크기 줄로 보여 준다 (1위도 같은 크기, 순위 숫자만 주황).
 * 처음에는 COLLAPSED_COUNT개만 보이고, setExpanded(true)면 전부(최대 10개) 보인다.
 * 예전 세로 목록(TrendAdapter · item_trend.xml)은 비교용으로 그대로 남겨 두었다.
 */
public class TrendRowAdapter extends RecyclerView.Adapter<TrendRowAdapter.Holder> {

    public static final int COLLAPSED_COUNT = 5;

    private final List<TrendItem> items = new ArrayList<>();
    private final TrendAdapter.OnItemClick listener;
    private final NumberFormat won = NumberFormat.getNumberInstance(Locale.KOREA);
    private boolean expanded = false;

    public TrendRowAdapter(TrendAdapter.OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<TrendItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    /** 실제로 받은 트렌드 개수 (화면에 보이는 줄 수와 다를 수 있음) */
    public int getTotalCount() {
        return items.size();
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trend_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        TrendItem item = items.get(position);

        h.rank.setText(String.valueOf(position + 1));
        h.rank.setTextColor(ContextCompat.getColor(h.rank.getContext(),
                position == 0 ? R.color.brand : R.color.ink));

        if (item.tag != null && !item.tag.trim().isEmpty()) {
            h.tag.setText(item.tag.trim());
            h.tag.setVisibility(View.VISIBLE);
        } else {
            h.tag.setVisibility(View.GONE);
        }
        h.title.setText(item.title);
        h.price.setText(item.price > 0 ? won.format(item.price) + "원" : "가격 정보 없음");
        ProductImages.load(h.image, item.image);   // 사진이 없으면 기본 이미지

        h.divider.setVisibility(position == getItemCount() - 1 ? View.GONE : View.VISIBLE);
        h.itemView.setOnClickListener(v -> listener.onClick(item));
        h.itemView.setContentDescription((position + 1) + "위 " + item.title + " " + h.price.getText());
    }

    @Override
    public int getItemCount() {
        return expanded ? items.size() : Math.min(COLLAPSED_COUNT, items.size());
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView rank, tag, title, price;
        final View divider;

        Holder(@NonNull View v) {
            super(v);
            rank = v.findViewById(R.id.trend_row_rank);
            image = v.findViewById(R.id.trend_row_image);
            tag = v.findViewById(R.id.trend_row_tag);
            title = v.findViewById(R.id.trend_row_title);
            price = v.findViewById(R.id.trend_row_price);
            divider = v.findViewById(R.id.trend_row_divider);
        }
    }
}
