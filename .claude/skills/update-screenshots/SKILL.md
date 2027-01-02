---
name: update-screenshots
description: Guide for updating existing README screenshot images and keeping them in sync with current UI.
---

# README.md のスクリーンショットを更新する

1. `android preview list :frontend:android:app --all` で Preview の完全修飾名を確認する。
2. README.md の先頭の表に掲載されている画像と対応する Preview を特定する。
3. `android preview render :frontend:android:app --fqn=<完全修飾名> --output=<対応するREADME/の画像パス>` で画像を更新する。
4. 画像を開いて内容を確認する。
