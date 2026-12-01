package com.mitun.files;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

/** The list/grid adapter: one screenful of cells for a folder of any size. */
final class FilesItemAdapter extends BaseAdapter {
    private final FilesActivity host;

    FilesItemAdapter(FilesActivity host) {
        this.host = host;
    }

    @Override
    public int getCount() {
        return host.browser.entries.size();
    }

    @Override
    public FileLogic.Entry getItem(int position) {
        return position < 0 || position >= host.browser.entries.size() ? null : host.browser.entries.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convert, ViewGroup parent) {
        ItemCell cell = convert instanceof ItemCell ? (ItemCell) convert
                : new ItemCell(host, host.theme, host.gridMode, host.dateFormat);
        FileLogic.Entry entry = getItem(position);
        cell.bind(entry, position % 2 == 0);
        host.thumbnails.bind(cell, entry, host.gridMode);
        return cell;
    }
}
