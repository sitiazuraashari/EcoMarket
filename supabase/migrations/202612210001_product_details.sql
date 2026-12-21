-- Apply in the Supabase SQL editor for the existing mobile schema.
begin;
alter table mobile.barang add column if not exists foto_urls jsonb not null default '[]'::jsonb;
alter table mobile.barang add column if not exists catatan_cacat text not null default '';
notify pgrst, 'reload schema';
commit;
