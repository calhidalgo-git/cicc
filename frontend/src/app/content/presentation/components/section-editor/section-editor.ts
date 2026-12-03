import { Component, inject } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { TranslatePipe } from '@ngx-translate/core';
import { ContentStore } from '../../../application/content.store';
import { SectionPage } from '../../../domain/model/section-page.entity';

type BlockGroup = FormGroup<{ title: FormControl<string>; bodyHtml: FormControl<string> }>;

/** Edits the theory of a section as HTML: the server sanitizes it when saving. */
@Component({
  selector: 'app-section-editor',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, TranslatePipe],
  templateUrl: './section-editor.html',
  styleUrl: './section-editor.css',
})
export class SectionEditor {
  readonly page = inject<SectionPage>(MAT_DIALOG_DATA);
  readonly store = inject(ContentStore);
  readonly #dialogRef = inject(MatDialogRef<SectionEditor>);
  readonly #fb = inject(FormBuilder).nonNullable;

  readonly form = this.#fb.group({
    title: [this.page.title, [Validators.required, Validators.maxLength(200)]],
    introHtml: [this.page.introHtml ?? ''],
    blocks: this.#fb.array<BlockGroup>(this.page.blocks.map((block) => this.#block(block.title, block.bodyHtml))),
  });

  constructor() {
    this.store.clearSaveError();
  }

  get blocks(): FormArray<BlockGroup> {
    return this.form.controls.blocks;
  }

  addBlock(): void {
    this.blocks.push(this.#block('', ''));
  }

  removeBlock(index: number): void {
    this.blocks.removeAt(index);
  }

  moveBlock(index: number, offset: -1 | 1): void {
    const target = index + offset;
    if (target < 0 || target >= this.blocks.length) return;
    const block = this.blocks.at(index);
    this.blocks.removeAt(index);
    this.blocks.insert(target, block);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.store.saveSectionPage(
      this.page.slug,
      {
        title: value.title.trim(),
        introHtml: value.introHtml,
        blocks: value.blocks.map((block) => ({ title: block.title.trim(), bodyHtml: block.bodyHtml })),
      },
      () => this.#dialogRef.close(true),
    );
  }

  #block(title: string, bodyHtml: string): BlockGroup {
    return this.#fb.group({
      title: [title, Validators.required],
      bodyHtml: [bodyHtml],
    });
  }
}
